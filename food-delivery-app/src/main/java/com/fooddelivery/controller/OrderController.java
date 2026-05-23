package com.fooddelivery.controller;

import com.fooddelivery.Security.CustomAuthenticationToken;
import com.fooddelivery.dto.OrderDTO;
import com.fooddelivery.entity.Order;
import com.fooddelivery.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Order", description = "Order management endpoints")
public class OrderController {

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

    // ==================== HELPER: Valid Status Transitions ====================
    private boolean isValidStatusTransition(String role, String currentStatus, String newStatus) {
        if (role.equals("USER")) {
            return currentStatus.equals("PENDING") && newStatus.equals("CANCELLED");
        } else if (role.equals("DRIVER")) {
            if (currentStatus.equals("ASSIGNED") && newStatus.equals("PICKED_UP")) return true;
            if (currentStatus.equals("PICKED_UP") && newStatus.equals("DELIVERED")) return true;
            return false;
        } else if (role.equals("ADMIN")) {
            if (currentStatus.equals("PENDING") && (newStatus.equals("CONFIRMED") || newStatus.equals("CANCELLED"))) return true;
            if (currentStatus.equals("CONFIRMED") && (newStatus.equals("PREPARING") || newStatus.equals("CANCELLED"))) return true;
            if (currentStatus.equals("PREPARING") && newStatus.equals("READY")) return true;
            if (currentStatus.equals("READY") && newStatus.equals("ASSIGNED")) return true;
            return false;
        }
        return false;
    }

    private Map<String, Object> error(String message) {
        return Map.of("status", "ERROR", "message", message);
    }

    private Map<String, Object> success(String message) {
        return Map.of("status", "SUCCESS", "message", message);
    }

    // ==================== ENDPOINTS ====================

    @PostMapping
    @Operation(summary = "Create new order", description = "Create a new order with restaurant and items")
    public ResponseEntity<?> createOrder(@RequestBody Order order) {
        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long userId = (Long) userInfo.get("userId");

        if (!role.equals("USER") && !role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only USER or ADMIN can create orders"));
        }

        // Set userId from authenticated user
        order.setUserId(userId);
        OrderDTO createdOrder = orderService.createOrder(order);
        return ResponseEntity.ok(createdOrder);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get order details", description = "Retrieve order information by ID")
    public ResponseEntity<?> getOrderById(@PathVariable Long id) {
        OrderDTO order = orderService.getOrderById(id);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long userId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !order.getUserId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own orders"));
        }

        if (role.equals("DRIVER") && !order.getDriverId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your assigned orders"));
        }

        return ResponseEntity.ok(order);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Update order status", description = "Update order status with proper role validation")
    public ResponseEntity<?> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody StatusRequest statusRequest) {

        OrderDTO order = orderService.getOrderById(id);

        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Order not found"));
        }

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long userId = (Long) userInfo.get("userId");
        String currentStatus = order.getStatus();
        String newStatus = statusRequest.getStatus();

        // ==================== USER VALIDATION ====================
        if (role.equals("USER")) {
            if (!order.getUserId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(error("You can only modify your own orders"));
            }
            if (!currentStatus.equals("PENDING")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(error("Orders can only be cancelled when PENDING. Current: " + currentStatus));
            }
            if (!newStatus.equals("CANCELLED")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(error("Users can only cancel orders"));
            }
        }
        // ==================== DRIVER VALIDATION ====================
        else if (role.equals("DRIVER")) {
            if (!order.getDriverId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(error("You can only update your own assigned orders"));
            }
            if (!isValidStatusTransition("DRIVER", currentStatus, newStatus)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(error("Invalid transition. Driver: ASSIGNED→PICKED_UP→DELIVERED"));
            }
        }
        // ==================== ADMIN VALIDATION ====================
        else if (role.equals("ADMIN")) {
            if (!isValidStatusTransition("ADMIN", currentStatus, newStatus)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(error("Invalid admin status transition"));
            }
        } else {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Unauthorized role: " + role));
        }

        OrderDTO updatedOrder = orderService.updateOrderStatus(id, newStatus);
        return ResponseEntity.ok(updatedOrder);
    }

    @PutMapping("/{orderId}/assign-driver/{driverId}")
    @Operation(summary = "Assign driver to order", description = "Assign a driver - ADMIN ONLY")
    public ResponseEntity<?> assignDriverToOrder(
            @PathVariable Long orderId,
            @PathVariable Long driverId) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");

        if (!role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only ADMIN can assign drivers"));
        }

        OrderDTO order = orderService.getOrderById(orderId);
        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Order not found"));
        }

        if (!order.getStatus().equals("CONFIRMED") && !order.getStatus().equals("READY")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Can only assign driver to CONFIRMED/READY orders. Current: " + order.getStatus()));
        }

        OrderDTO updatedOrder = orderService.assignDriverToOrder(orderId, driverId);
        return ResponseEntity.ok(updatedOrder);
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "Get user orders", description = "Retrieve all orders by a specific user")
    public ResponseEntity<?> getUserOrders(@PathVariable Long userId) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !userId.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own orders"));
        }

        List<OrderDTO> orders = orderService.getOrdersByUserId(userId);
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/driver/{driverId}")
    @Operation(summary = "Get driver orders", description = "Retrieve all orders assigned to a specific driver")
    public ResponseEntity<?> getDriverOrders(@PathVariable Long driverId) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("DRIVER") && !driverId.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own assigned orders"));
        }

        List<OrderDTO> orders = orderService.getOrdersByDriverId(driverId);
        return ResponseEntity.ok(orders);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel order", description = "Cancel an existing order - PENDING only")
    public ResponseEntity<?> cancelOrder(@PathVariable Long id) {

        OrderDTO order = orderService.getOrderById(id);

        if (order == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(error("Order not found"));
        }

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long userId = (Long) userInfo.get("userId");

        // ==================== USER VALIDATION ====================
        if (role.equals("USER")) {
            if (!order.getUserId().equals(userId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(error("You can only cancel your own orders"));
            }
            if (!order.getStatus().equals("PENDING")) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(error("Only PENDING orders can be cancelled"));
            }
        }
        // ==================== ADMIN CHECK ====================
        else if (!role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only USER (own orders) or ADMIN can cancel"));
        }

        orderService.updateOrderStatus(id, "CANCELLED");
        return ResponseEntity.ok(success("Order cancelled successfully"));
    }

    public static class StatusRequest {
        private String status;

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }
}