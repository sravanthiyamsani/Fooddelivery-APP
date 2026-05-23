package com.fooddelivery.service;

import com.fooddelivery.dto.MenuItemDTO;
import com.fooddelivery.dto.RestaurantDTO;
import com.fooddelivery.entity.MenuItem;
import com.fooddelivery.entity.Restaurant;
import com.fooddelivery.repository.RestaurantRepository;
import com.fooddelivery.repository.MenuItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class RestaurantService {

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private MenuItemRepository menuItemRepository;

    public RestaurantDTO createRestaurant(Restaurant restaurant) {
        Restaurant savedRestaurant = restaurantRepository.save(restaurant);
        return convertToDTO(savedRestaurant);
    }

    public RestaurantDTO getRestaurantById(Long id) {
        Optional<Restaurant> restaurant = restaurantRepository.findById(id);
        return restaurant.map(this::convertToDTO).orElse(null);
    }

    public List<RestaurantDTO> getAllRestaurants() {
        return restaurantRepository.findAll().stream().map(this::convertToDTO).collect(Collectors.toList());
    }

    public RestaurantDTO updateRestaurant(Long id, Restaurant restaurant) {
        Optional<Restaurant> existingRestaurant = restaurantRepository.findById(id);
        if (existingRestaurant.isPresent()) {
            Restaurant restaurantToUpdate = existingRestaurant.get();
            restaurantToUpdate.setName(restaurant.getName());
            restaurantToUpdate.setAddress(restaurant.getAddress());
            restaurantToUpdate.setPhone(restaurant.getPhone());
            restaurantToUpdate.setCuisineType(restaurant.getCuisineType());
            restaurantToUpdate.setRating(restaurant.getRating());
            return convertToDTO(restaurantRepository.save(restaurantToUpdate));
        }
        return null;
    }

    public boolean deleteRestaurant(Long id) {
        if (restaurantRepository.existsById(id)) {
            restaurantRepository.deleteById(id);
            return true;
        }
        return false;
    }

    public MenuItemDTO addMenuItem(Long restaurantId, MenuItem menuItem) {
        Optional<Restaurant> restaurant = restaurantRepository.findById(restaurantId);
        if (restaurant.isPresent()) {
            menuItem.setRestaurantId(restaurantId);
            MenuItem savedItem = menuItemRepository.save(menuItem);
            return convertMenuItemToDTO(savedItem);
        }
        return null;
    }

    public List<MenuItemDTO> getMenuByRestaurant(Long restaurantId) {
        return menuItemRepository.findByRestaurantId(restaurantId).stream()
                .map(this::convertMenuItemToDTO)
                .collect(Collectors.toList());
    }

    private RestaurantDTO convertToDTO(Restaurant restaurant) {
        List<MenuItemDTO> menu = menuItemRepository.findByRestaurantId(restaurant.getId())
                .stream()
                .map(this::convertMenuItemToDTO)
                .collect(Collectors.toList());

        return new RestaurantDTO(
                restaurant.getId(),
                restaurant.getName(),
                restaurant.getAddress(),
                restaurant.getPhone(),
                restaurant.getCuisineType(),
                restaurant.getRating(),
                menu
        );
    }

    private MenuItemDTO convertMenuItemToDTO(MenuItem menuItem) {
        return new MenuItemDTO(
                menuItem.getId(),
                menuItem.getItemName(),
                menuItem.getDescription(),
                menuItem.getPrice(),
                menuItem.getRestaurantId()
        );
    }
}