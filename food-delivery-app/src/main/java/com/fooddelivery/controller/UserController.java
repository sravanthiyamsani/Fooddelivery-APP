package com.fooddelivery.controller;

import com.fooddelivery.Security.CustomAuthenticationToken;
import com.fooddelivery.dto.OrderDTO;
import com.fooddelivery.dto.UserDTO;
import com.fooddelivery.entity.Order;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.UserService;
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
@RequestMapping("/api/users")
@Tag(name = "User", description = "User related endpoints")
public class UserController {

    @Autowired
    private UserService userService;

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

    @GetMapping("/{id}")
    @Operation(summary = "Get user details", description = "Retrieve user information by ID")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own profile"));
        }

        UserDTO user = userService.getUserById(id);
        return user != null ? ResponseEntity.ok(user) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user profile", description = "Update user information like phone, address")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody UserDTO userDTO) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !id.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only update your own profile"));
        }

        com.fooddelivery.entity.User user = new com.fooddelivery.entity.User();
        user.setFullName(userDTO.getFullName());
        user.setPhone(userDTO.getPhone());
        user.setAddress(userDTO.getAddress());

        UserDTO updatedUser = userService.updateUser(id, user);
        return updatedUser != null ? ResponseEntity.ok(updatedUser) : ResponseEntity.notFound().build();
    }

    @PostMapping("/{userId}/orders")
    @Operation(summary = "Place an order", description = "User places a new food order")
    public ResponseEntity<?> placeOrder(@PathVariable Long userId, @RequestBody Order order) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !userId.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only place orders for yourself"));
        }

        order.setUserId(userId);
        OrderDTO createdOrder = orderService.createOrder(order);
        return ResponseEntity.ok(createdOrder);
    }

    @GetMapping("/{userId}/orders")
    @Operation(summary = "Get user orders", description = "Retrieve all orders placed by the user")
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

    @GetMapping("/{userId}/orders/{orderId}")
    @Operation(summary = "Get order details with driver info", description = "Get specific order details")
    public ResponseEntity<?> getOrderWithDriverInfo(@PathVariable Long userId, @PathVariable Long orderId) {

        OrderDTO order = orderService.getOrderById(orderId);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");
        Long currentUserId = (Long) userInfo.get("userId");

        // ==================== ACCESS CONTROL ====================
        if (role.equals("USER") && !userId.equals(currentUserId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("You can only view your own orders"));
        }

        if (!order.getUserId().equals(userId)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        return ResponseEntity.ok(order);
    }
}