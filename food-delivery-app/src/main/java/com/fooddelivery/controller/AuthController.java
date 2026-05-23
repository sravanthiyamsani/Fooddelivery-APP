package com.fooddelivery.controller;

import com.fooddelivery.dto.AdminDTO;
import com.fooddelivery.dto.UserDTO;
import com.fooddelivery.entity.Admin;
import com.fooddelivery.entity.User;
import com.fooddelivery.Security.JwtTokenProvider;
import com.fooddelivery.service.AdminService;
import com.fooddelivery.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "User and Admin authentication endpoints")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ==================== User Registration ====================

    @PostMapping("/register")
    @Operation(summary = "Register new user", description = "Create a new user account")
    public ResponseEntity<UserDTO> registerUser(@RequestBody User user) {
        UserDTO registeredUser = userService.registerUser(user);
        return ResponseEntity.ok(registeredUser);
    }

    // ==================== User Login ====================

    @PostMapping("/login")
    @Operation(summary = "User login", description = "Authenticate user and get JWT token")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest loginRequest) {
        Optional<User> user = userService.findByUsername(loginRequest.getUsername());

        if (user.isPresent() && passwordEncoder.matches(loginRequest.getPassword(), user.get().getPassword())) {
            // ==================== UPDATED: Pass userId to token generation ====================
            String token = jwtTokenProvider.generateTokenFromUsername(
                    user.get().getUsername(),
                    user.get().getRole(),
                    user.get().getId()  // ← NEW: Pass userId
            );

            Map<String, Object> response = new HashMap<>();
            response.put("token", token);
            response.put("message", "Login successful");
            response.put("role", user.get().getRole());
            response.put("userId", user.get().getId());
            response.put("username", user.get().getUsername());
            return ResponseEntity.ok(response);
        }

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("message", "Invalid username or password");
        return ResponseEntity.status(401).body(errorResponse);
    }

    // ==================== Admin Login ====================

    @PostMapping("/admin/login")
    @Operation(summary = "Admin login", description = "Authenticate admin and get JWT token")
    public ResponseEntity<Map<String, Object>> adminLogin(@RequestBody LoginRequest loginRequest) {
        Optional<Admin> admin = adminService.findByUsername(loginRequest.getUsername());

        if (admin.isPresent() && admin.get().getActive() &&
                passwordEncoder.matches(loginRequest.getPassword(), admin.get().getPassword())) {

            // ==================== UPDATED: Pass userId to token generation ====================
            String token = jwtTokenProvider.generateTokenFromUsername(
                    admin.get().getUsername(),
                    "ADMIN",
                    admin.get().getId()  // ← NEW: Pass userId
            );

            Map<String, Object> response = new HashMap<>();
            response.put("token", token);
            response.put("message", "Admin login successful");
            response.put("role", "ADMIN");
            response.put("adminId", admin.get().getId());
            response.put("username", admin.get().getUsername());
            return ResponseEntity.ok(response);
        }

        Map<String, Object> errorResponse = new HashMap<>();
        errorResponse.put("message", "Invalid username, password, or admin account is inactive");
        return ResponseEntity.status(401).body(errorResponse);
    }

    // ==================== Admin Registration ====================

    @PostMapping("/admin/register")
    @Operation(summary = "Register new admin", description = "Create a new admin account")
    public ResponseEntity<AdminDTO> registerAdmin(@RequestBody Admin admin) {
        AdminDTO registeredAdmin = adminService.createAdmin(admin);
        return ResponseEntity.ok(registeredAdmin);
    }

    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}