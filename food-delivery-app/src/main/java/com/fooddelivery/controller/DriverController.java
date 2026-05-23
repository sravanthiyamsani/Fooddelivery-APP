package com.fooddelivery.controller;

import com.fooddelivery.Security.CustomAuthenticationToken;
import com.fooddelivery.dto.DriverDTO;
import com.fooddelivery.dto.OrderDTO;
import com.fooddelivery.entity.Driver;
import com.fooddelivery.service.DriverService;
import com.fooddelivery.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/drivers")
@Tag(name = "Driver", description = "Driver related endpoints")
public class DriverController {

    @Autowired
    private DriverService driverService;

    @Autowired
    private OrderService orderService;

    // ==================== HELPER: Get Current User Info ====================
    private Map<String, Object> getCurrentUserInfo() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth instanceof CustomAuthenticationToken) {
            CustomAuthenticationToken customAuth = (CustomAuthenticationToken) auth;
            return Map.of(
                    "userId", customAuth.getUserId(),
                    "username", customAuth.getName(),
                    "role", customAuth.getRole()
            );
        }

        return Map.of(
                "userId", null,
                "username", auth.getName(),
                "role", "USER"
        );
    }

    private Map<String, Object> error(String message) {
        return Map.of("status", "ERROR", "message", message);
    }

    // ==================== DRIVER REGISTRATION ====================
    @PostMapping("/register")
    @Operation(summary = "Driver registration", description = "Driver creates their profile after login with DRIVER role")
    public ResponseEntity<?> registerDriver(@RequestBody DriverRegistrationRequest request) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== AUTHORIZATION: DRIVER ONLY ====================
        if (!role.equals("DRIVER")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only users with DRIVER role can register a driver profile"));
        }

        // ==================== VALIDATION ====================
        if (request.getName() == null || request.getName().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Driver name cannot be blank"));
        }

        if (request.getPhone() == null || request.getPhone().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Phone number cannot be blank"));
        }

        if (request.getLicenseNumber() == null || request.getLicenseNumber().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("License number cannot be blank"));
        }

        if (request.getVehicleType() == null || request.getVehicleType().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Vehicle type cannot be blank"));
        }

        // ==================== CREATE DRIVER PROFILE ====================
        try {
            Driver driver = new Driver();
            driver.setId(currentUserId);  // Driver ID = User ID from JWT
            driver.setName(request.getName());
            driver.setPhone(request.getPhone());
            driver.setLicenseNumber(request.getLicenseNumber());
            driver.setVehicleType(request.getVehicleType());
            driver.setStatus("AVAILABLE");
            driver.setLatitude(request.getLatitude() != null ? request.getLatitude() : 0.0);
            driver.setLongitude(request.getLongitude() != null ? request.getLongitude() : 0.0);

            DriverDTO createdDriver = driverService.createDriver(driver);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of(
                            "status", "SUCCESS",
                            "message", "Driver profile created successfully",
                            "data", createdDriver
                    ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Failed to create driver profile: " + e.getMessage()));
        }
    }

    // ==================== GET DRIVER PROFILE ====================
    @GetMapping("/{id}")
    @Operation(summary = "Get driver details", description = "Retrieve driver information by ID")
    public ResponseEntity<?> getDriverById(@PathVariable Long id) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own profile"));
        }

        DriverDTO driver = driverService.getDriverById(id);

        if (driver == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Driver profile not found. Please register first by calling POST /api/drivers/register"));
        }

        return ResponseEntity.ok(driver);
    }

    // ==================== UPDATE DRIVER LOCATION ====================
    @PutMapping("/{id}/location")
    @Operation(summary = "Update driver location", description = "Update latitude and longitude")
    public ResponseEntity<?> updateLocation(@PathVariable Long id, @RequestBody LocationRequest locationRequest) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only update your own location"));
        }

        // ==================== VALIDATION ====================
        if (locationRequest.getLatitude() == null || locationRequest.getLongitude() == null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Latitude and longitude are required"));
        }

        DriverDTO updatedDriver = driverService.updateDriverLocation(id, locationRequest.getLatitude(), locationRequest.getLongitude());

        if (updatedDriver == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Driver not found"));
        }

        return ResponseEntity.ok(updatedDriver);
    }

    // ==================== UPDATE DRIVER STATUS ====================
    @PutMapping("/{id}/status")
    @Operation(summary = "Update driver status", description = "Update status (AVAILABLE, BUSY, OFFLINE)")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody StatusRequest statusRequest) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only update your own status"));
        }

        String status = statusRequest.getStatus();
        if (!isValidDriverStatus(status)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Invalid status. Allowed: AVAILABLE, BUSY, OFFLINE"));
        }

        DriverDTO updatedDriver = driverService.updateDriverStatus(id, status);

        if (updatedDriver == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Driver not found"));
        }

        return ResponseEntity.ok(updatedDriver);
    }

    // ==================== GET DRIVER'S ASSIGNED ORDERS ====================
    @GetMapping("/{id}/orders")
    @Operation(summary = "Get driver's assigned orders", description = "Retrieve all assigned orders")
    public ResponseEntity<?> getDriverOrders(@PathVariable Long id) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own assigned orders"));
        }

        List<OrderDTO> orders = orderService.getOrdersByDriverId(id);
        return ResponseEntity.ok(orders);
    }

    // ==================== UPDATE ORDER STATUS ====================
    @PutMapping("/{id}/orders/{orderId}/status")
    @Operation(summary = "Update order status", description = "Driver updates assigned order status (ASSIGNED→PICKED_UP→DELIVERED)")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @PathVariable Long orderId,
            @RequestBody StatusRequest statusRequest) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only update your own assigned orders"));
        }

        OrderDTO order = orderService.getOrderById(orderId);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Order not found"));
        }

        if (!order.getDriverId().equals(id)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("This order is not assigned to this driver"));
        }

        // ==================== VALIDATION: Valid status transitions ====================
        String currentStatus = order.getStatus();
        String newStatus = statusRequest.getStatus();

        if (!isValidStatusTransition(currentStatus, newStatus)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Invalid status transition. Valid transitions: ASSIGNED→PICKED_UP→DELIVERED"));
        }

        OrderDTO updatedOrder = orderService.updateOrderStatus(orderId, newStatus);
        return ResponseEntity.ok(updatedOrder);
    }

    // ==================== HELPER METHODS ====================
    private boolean isValidDriverStatus(String status) {
        return status.equals("AVAILABLE") || status.equals("BUSY") || status.equals("OFFLINE");
    }

    private boolean isValidStatusTransition(String currentStatus, String newStatus) {
        if (currentStatus.equals("ASSIGNED") && newStatus.equals("PICKED_UP")) return true;
        if (currentStatus.equals("PICKED_UP") && newStatus.equals("DELIVERED")) return true;
        return false;
    }

    // ==================== REQUEST/RESPONSE CLASSES ====================

    public static class DriverRegistrationRequest {
        private String name;
        private String phone;
        private String licenseNumber;
        private String vehicleType;
        private Double latitude;
        private Double longitude;

        public DriverRegistrationRequest() {}

        public DriverRegistrationRequest(String name, String phone, String licenseNumber, String vehicleType, Double latitude, Double longitude) {
            this.name = name;
            this.phone = phone;
            this.licenseNumber = licenseNumber;
            this.vehicleType = vehicleType;
            this.latitude = latitude;
            this.longitude = longitude;
        }

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }

        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }

        public String getLicenseNumber() { return licenseNumber; }
        public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

        public String getVehicleType() { return vehicleType; }
        public void setVehicleType(String vehicleType) { this.vehicleType = vehicleType; }

        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }

        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
    }

    public static class LocationRequest {
        private Double latitude;
        private Double longitude;

        public Double getLatitude() { return latitude; }
        public void setLatitude(Double latitude) { this.latitude = latitude; }
        public Double getLongitude() { return longitude; }
        public void setLongitude(Double longitude) { this.longitude = longitude; }
    }

    public static class StatusRequest {
        private String status;

        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}