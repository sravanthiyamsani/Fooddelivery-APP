package com.fooddelivery.service;

import com.fooddelivery.dto.MenuItemDTO;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.repository.MenuItemRepository;
import com.fooddelivery.repository.RestaurantRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class MenuService {

    @Autowired
    private MenuItemRepository menuItemRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    public MenuItemDTO addMenuItem(Long restaurantId, MenuItem menuItem) {
        Optional<Restaurant> restaurant = restaurantRepository.findById(restaurantId);
        if (restaurant.isPresent()) {
            menuItem.setRestaurantId(restaurantId);
            MenuItem savedItem = menuItemRepository.save(menuItem);
            return convertToDTO(savedItem);
        }
        return null;
    }

    public MenuItemDTO getMenuItemById(Long id) {
        return menuItemRepository.findById(id).map(this::convertToDTO).orElse(null);
    }

    public List<MenuItemDTO> getMenuItemsByRestaurant(Long restaurantId) {
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public MenuItemDTO updateMenuItem(Long id, MenuItem menuItem) {
        Optional<MenuItem> existingItem = menuItemRepository.findById(id);
        if (existingItem.isPresent()) {
            MenuItem itemToUpdate = existingItem.get();
            itemToUpdate.setItemName(menuItem.getItemName());
            itemToUpdate.setDescription(menuItem.getDescription());
            itemToUpdate.setPrice(menuItem.getPrice());
            return convertToDTO(menuItemRepository.save(itemToUpdate));
        }
        return null;
    }

    public boolean deleteMenuItem(Long id) {
        if (menuItemRepository.existsById(id)) {
            menuItemRepository.deleteById(id);
            return true;
        }
        return false;
    }

    public List<MenuItemDTO> getAllMenuItems() {
        return menuItemRepository.findAll().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private MenuItemDTO convertToDTO(MenuItem menuItem) {
        return new MenuItemDTO(
                menuItem.getId(),
                menuItem.getItemName(),
                menuItem.getDescription(),
                menuItem.getPrice(),
                menuItem.getRestaurantId()
        );
    }
}