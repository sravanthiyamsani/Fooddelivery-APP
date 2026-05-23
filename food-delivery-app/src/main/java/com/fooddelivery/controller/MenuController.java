package com.fooddelivery.controller;

import com.fooddelivery.Security.CustomAuthenticationToken;
import com.fooddelivery.dto.MenuItemDTO;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.service.MenuService;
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
@RequestMapping("/api/menu")
@Tag(name = "Menu", description = "Menu management endpoints")
public class MenuController {

    @Autowired
    private MenuService menuService;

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

    // ==================== READ OPERATIONS (PUBLIC) ====================

    @GetMapping
    @Operation(summary = "Get all menu items", description = "Retrieve all menu items from all restaurants")
    public ResponseEntity<List<MenuItemDTO>> getAllMenuItems() {
        List<MenuItemDTO> items = menuService.getAllMenuItems();
        return ResponseEntity.ok(items);
        // ✅ Anyone can read menu items
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get menu item details", description = "Retrieve specific menu item by ID")
    public ResponseEntity<MenuItemDTO> getMenuItemById(@PathVariable Long id) {
        MenuItemDTO item = menuService.getMenuItemById(id);
        return item != null ? ResponseEntity.ok(item) : ResponseEntity.notFound().build();
        // ✅ Anyone can read menu items
    }

    @GetMapping("/restaurant/{restaurantId}")
    @Operation(summary = "Get menu by restaurant", description = "Retrieve all menu items for a specific restaurant")
    public ResponseEntity<List<MenuItemDTO>> getMenuByRestaurant(@PathVariable Long restaurantId) {
        List<MenuItemDTO> items = menuService.getMenuItemsByRestaurant(restaurantId);
        return ResponseEntity.ok(items);
        // ✅ Anyone can read menu items
    }

    // ==================== WRITE OPERATIONS (ADMIN ONLY) ====================

    @PostMapping("/restaurant/{restaurantId}")
    @Operation(summary = "Add menu item", description = "Add a new menu item to a restaurant - ADMIN ONLY")
    public ResponseEntity<?> addMenuItem(
            @PathVariable Long restaurantId,
            @RequestBody MenuItem menuItem) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");

        // ==================== AUTHORIZATION: ADMIN ONLY ====================
        if (!role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only ADMIN can add menu items"));
        }

        MenuItemDTO createdItem = menuService.addMenuItem(restaurantId, menuItem);
        return createdItem != null ? ResponseEntity.ok(createdItem) : ResponseEntity.notFound().build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update menu item", description = "Update an existing menu item - ADMIN ONLY")
    public ResponseEntity<?> updateMenuItem(
            @PathVariable Long id,
            @RequestBody MenuItem menuItem) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");

        // ==================== AUTHORIZATION: ADMIN ONLY ====================
        if (!role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only ADMIN can update menu items"));
        }

        MenuItemDTO updatedItem = menuService.updateMenuItem(id, menuItem);
        return updatedItem != null ? ResponseEntity.ok(updatedItem) : ResponseEntity.notFound().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete menu item", description = "Remove a menu item from the system - ADMIN ONLY")
    public ResponseEntity<?> deleteMenuItem(@PathVariable Long id) {

        Map<String, Object> userInfo = getCurrentUserInfo();
        String role = (String) userInfo.get("role");

        // ==================== AUTHORIZATION: ADMIN ONLY ====================
        if (!role.equals("ADMIN")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(error("Only ADMIN can delete menu items"));
        }

        boolean deleted = menuService.deleteMenuItem(id);
        return deleted ? ResponseEntity.ok(Map.of("status", "SUCCESS", "message", "Menu item deleted successfully"))
                : ResponseEntity.notFound().build();
    }
}