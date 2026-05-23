package com.fooddelivery.dto;

import java.util.List;

public class RestaurantDTO {
    private Long id;
    private String name;
    private String address;
    private String phone;
    private String cuisineType;
    private Double rating;
    private List<MenuItemDTO> menu;

    public RestaurantDTO() {
    }

    public RestaurantDTO(Long id, String name, String address, String phone, String cuisineType, Double rating, List<MenuItemDTO> menu) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.cuisineType = cuisineType;
        this.rating = rating;
        this.menu = menu;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCuisineType() {
        return cuisineType;
    }

    public void setCuisineType(String cuisineType) {
        this.cuisineType = cuisineType;
    }

    public Double getRating() {
        return rating;
    }

    public void setRating(Double rating) {
        this.rating = rating;
    }

    public List<MenuItemDTO> getMenu() {
        return menu;
    }

    public void setMenu(List<MenuItemDTO> menu) {
        this.menu = menu;
    }
}