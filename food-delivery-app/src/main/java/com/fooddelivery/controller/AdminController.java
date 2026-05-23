package com.fooddelivery.controller;

import com.fooddelivery.dto.AdminDTO;
import com.fooddelivery.dto.UserDTO;
import com.fooddelivery.dto.RestaurantDTO;
import com.fooddelivery.entity.Admin;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.entity.User;
import com.fooddelivery.service.AdminService;
import com.fooddelivery.service.RestaurantService;
import com.fooddelivery.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin Management", description = "Admin-exclusive endpoints for user roles, restaurant management, and admin control")
public class AdminController {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private UserService userService;

    @Autowired
    private AdminService adminService;

    // ==================== HELPER METHODS ====================
    private Map<String, Object> error(String message) {
        return Map.of("status", "ERROR", "message", message);
    }

    private Map<String, Object> success(String message) {
        return Map.of("status", "SUCCESS", "message", message);
    }

    // ==================== USER ROLE MANAGEMENT (ADMIN EXCLUSIVE) ====================

    @GetMapping("/users")
    @Operation(summary = "Get all users", description = "Admin views all registered users in the system")
    public ResponseEntity<?> getAllUsers() {
        List<UserDTO> users = userService.getAllUsers();
        return ResponseEntity.ok(users);
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Get user details", description = "Admin views details of a specific user")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        UserDTO user = userService.getUserById(id);
        return user != null ? ResponseEntity.ok(user) : ResponseEntity.notFound().build();
    }

    @PutMapping("/users/{id}/role")
    @Operation(summary = "Assign role to user", description = "Admin assigns a role (USER, DRIVER) to a user")
    public ResponseEntity<?> assignRoleToUser(
            @PathVariable Long id,
            @RequestBody RoleAssignmentRequest request) {

        if (request.getRole() == null || request.getRole().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Role cannot be blank"));
        }

        String role = request.getRole().toUpperCase();

        if (!isValidRole(role)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Invalid role. Allowed roles: USER, DRIVER"));
        }

        try {
            UserDTO updatedUser = userService.assignRoleToUser(id, role);

            if (updatedUser == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(error("User not found with ID: " + id));
            }

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "Role '" + role + "' assigned to user successfully",
                    "data", updatedUser
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("Failed to assign role: " + e.getMessage()));
        }
    }

    @PostMapping("/users/{id}/make-driver")
    @Operation(summary = "Make user a driver", description = "Admin assigns DRIVER role to a user (shortcut)")
    public ResponseEntity<?> makeUserDriver(@PathVariable Long id) {
        try {
            UserDTO updatedUser = userService.assignRoleToUser(id, "DRIVER");

            if (updatedUser == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(error("User not found with ID: " + id));
            }

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "User has been assigned DRIVER role. They can now register their driver profile.",
                    "data", updatedUser
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("Failed to assign DRIVER role: " + e.getMessage()));
        }
    }

    @PostMapping("/users/{id}/make-user")
    @Operation(summary = "Make user a regular user", description = "Admin assigns USER role to a user (shortcut)")
    public ResponseEntity<?> makeUserRegular(@PathVariable Long id) {
        try {
            UserDTO updatedUser = userService.assignRoleToUser(id, "USER");

            if (updatedUser == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(error("User not found with ID: " + id));
            }

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", "User role has been changed to USER",
                    "data", updatedUser
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("Failed to assign USER role: " + e.getMessage()));
        }
    }

    @GetMapping("/users/role/{role}")
    @Operation(summary = "Get users by role", description = "Admin views all users with a specific role (USER or DRIVER)")
    public ResponseEntity<?> getUsersByRole(@PathVariable String role) {
        String roleUpper = role.toUpperCase();

        if (!isValidRole(roleUpper)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(error("Invalid role. Allowed roles: USER, DRIVER"));
        }

        try {
            List<UserDTO> users = userService.getUsersByRole(roleUpper);
            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "role", roleUpper,
                    "count", users.size(),
                    "data", users
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error("Failed to fetch users: " + e.getMessage()));
        }
    }

    // ==================== RESTAURANT MANAGEMENT (ADMIN EXCLUSIVE) ====================

    @PostMapping("/restaurants")
    @Operation(summary = "Create new restaurant", description = "Admin creates a new restaurant on the platform (ADMIN ONLY)")
    public ResponseEntity<RestaurantDTO> createRestaurant(@RequestBody Restaurant restaurant) {
        RestaurantDTO createdRestaurant = restaurantService.createRestaurant(restaurant);
        return ResponseEntity.ok(createdRestaurant);
    }

    @PutMapping("/restaurants/{id}")
    @Operation(summary = "Update restaurant", description = "Admin updates restaurant information (ADMIN ONLY)")
    public ResponseEntity<RestaurantDTO> updateRestaurant(@PathVariable Long id, @RequestBody Restaurant restaurant) {
        RestaurantDTO updatedRestaurant = restaurantService.updateRestaurant(id, restaurant);
        return updatedRestaurant != null ? ResponseEntity.ok(updatedRestaurant) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/restaurants/{id}")
    @Operation(summary = "Delete restaurant", description = "Admin removes a restaurant from the platform (ADMIN ONLY)")
    public ResponseEntity<String> deleteRestaurant(@PathVariable Long id) {
        boolean deleted = restaurantService.deleteRestaurant(id);
        return deleted ? ResponseEntity.ok("Restaurant deleted successfully") : ResponseEntity.notFound().build();
    }

    // ==================== ADMIN MANAGEMENT (SUPER ADMIN ONLY) ====================

    @PostMapping("/create-admin")
    @Operation(summary = "Create new admin", description = "Super admin creates a new admin user")
    public ResponseEntity<AdminDTO> createAdmin(@RequestBody Admin admin) {
        AdminDTO createdAdmin = adminService.createAdmin(admin);
        return ResponseEntity.ok(createdAdmin);
    }

    @GetMapping("/admins")
    @Operation(summary = "Get all admins", description = "View all admin users in the system")
    public ResponseEntity<List<AdminDTO>> getAllAdmins() {
        List<AdminDTO> admins = adminService.getAllAdmins();
        return ResponseEntity.ok(admins);
    }

    @GetMapping("/admins/{id}")
    @Operation(summary = "Get admin details", description = "View details of a specific admin user")
    public ResponseEntity<AdminDTO> getAdminById(@PathVariable Long id) {
        AdminDTO admin = adminService.getAdminById(id);
        return admin != null ? ResponseEntity.ok(admin) : ResponseEntity.notFound().build();
    }

    @PutMapping("/admins/{id}")
    @Operation(summary = "Update admin", description = "Update admin user information (name, email, phone)")
    public ResponseEntity<AdminDTO> updateAdmin(@PathVariable Long id, @RequestBody Admin admin) {
        AdminDTO updatedAdmin = adminService.updateAdmin(id, admin);
        return updatedAdmin != null ? ResponseEntity.ok(updatedAdmin) : ResponseEntity.notFound().build();
    }

    @PutMapping("/admins/{id}/deactivate")
    @Operation(summary = "Deactivate admin", description = "Deactivate an admin user account")
    public ResponseEntity<String> deactivateAdmin(@PathVariable Long id) {
        boolean deactivated = adminService.deactivateAdmin(id);
        return deactivated ? ResponseEntity.ok("Admin deactivated successfully") : ResponseEntity.notFound().build();
    }

    // ==================== HELPER METHODS ====================

    private boolean isValidRole(String role) {
        return role.equals("USER") || role.equals("DRIVER");
    }

    // ==================== REQUEST CLASSES ====================

    public static class RoleAssignmentRequest {
        private String role;

        public RoleAssignmentRequest() {}

        public RoleAssignmentRequest(String role) {
            this.role = role;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }
    }
}