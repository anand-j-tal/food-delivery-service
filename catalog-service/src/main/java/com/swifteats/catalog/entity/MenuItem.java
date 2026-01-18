package com.swifteats.catalog.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;

/**
 * Menu item entity embedded within Restaurant document.
 * Represents a food item available at a restaurant.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MenuItem {
    private String id;
    private String name;
    private String description;
    private String category; // e.g., "Main Course", "Dessert", "Beverage"
    private BigDecimal price;
    private Boolean isAvailable;
    private String imageUrl;
    private Integer preparationTimeMinutes;
}
