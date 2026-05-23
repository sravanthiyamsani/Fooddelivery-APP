package com.fooddelivery.dto;

public class MenuItemDTO {
    private Long id;
    private String itemName;
    private String description;
    private Double price;
    private Long restaurantId;

    public MenuItemDTO() {
    }

    public MenuItemDTO(Long id, String itemName, String description, Double price, Long restaurantId) {
        this.id = id;
        this.itemName = itemName;
        this.description = description;
        this.price = price;
        this.restaurantId = restaurantId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Double getPrice() {
        return price;
    }

    public void setPrice(Double price) {
        this.price = price;
    }

    public Long getRestaurantId() {
        return restaurantId;
    }

    public void setRestaurantId(Long restaurantId) {
        this.restaurantId = restaurantId;
    }
}