package com.swifteats.catalog.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Restaurant entity stored in MongoDB.
 * Represents a restaurant in the SwiftEats platform.
 */
@Document(collection = "restaurants")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Restaurant {
    @Id
    private String id;

    @Indexed
    private String name;

    private String description;
    private String cuisineType;
    private String address;
    private String city;
    private String state; // Maharashtra
    private String pincode;
    private String phone;
    private String email;

    @Builder.Default
    private Double rating = 0.0;

    @Builder.Default
    private Integer totalRatings = 0;

    @Builder.Default
    private Boolean isActive = true;

    @Builder.Default
    private List<MenuItem> menuItems = new ArrayList<>();
}
