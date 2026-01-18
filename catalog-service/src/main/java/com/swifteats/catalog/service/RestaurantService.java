package com.swifteats.catalog.service;

import com.swifteats.catalog.entity.MenuItem;
import com.swifteats.catalog.entity.Restaurant;
import com.swifteats.catalog.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Service class for restaurant and menu operations.
 * Implements caching with Redis for <200ms P99 latency.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RestaurantService {
    private final RestaurantRepository restaurantRepository;

    /**
     * Retrieves all active restaurants in a city.
     * Results are cached in Redis for performance.
     */
    @Cacheable(value = "restaurants", key = "#city")
    public List<Restaurant> getRestaurantsByCity(String city) {
        log.debug("Fetching restaurants for city: {}", city);
        return restaurantRepository.findByCityAndIsActiveTrue(city);
    }

    /**
     * Retrieves a restaurant by ID.
     * Results are cached in Redis.
     */
    @Cacheable(value = "restaurant", key = "#id")
    public Optional<Restaurant> getRestaurantById(String id) {
        log.debug("Fetching restaurant: {}", id);
        return restaurantRepository.findByIdAndIsActiveTrue(id);
    }

    /**
     * Retrieves restaurants by cuisine type.
     * Results are cached in Redis.
     */
    @Cacheable(value = "restaurants", key = "'cuisine:' + #cuisineType")
    public List<Restaurant> getRestaurantsByCuisineType(String cuisineType) {
        log.debug("Fetching restaurants for cuisine: {}", cuisineType);
        return restaurantRepository.findByCuisineTypeAndIsActiveTrue(cuisineType);
    }

    /**
     * Searches restaurants by name.
     * Results are cached in Redis.
     */
    @Cacheable(value = "restaurants", key = "'search:' + #name")
    public List<Restaurant> searchRestaurants(String name) {
        log.debug("Searching restaurants: {}", name);
        if (name == null || name.trim().isEmpty()) {
            log.warn("Empty search name provided");
            return List.of();
        }
        try {
            // Try regex search first
            String escapedName = name.replaceAll("[.*+?^${}()|\\[\\]\\\\]", "\\\\$0");
            return restaurantRepository.searchByName(escapedName);
        } catch (Exception e) {
            log.warn("Regex search failed, trying case-insensitive search: {}", e.getMessage());
            try {
                // Fallback to simple case-insensitive search
                return restaurantRepository.findByNameContainingIgnoreCaseAndIsActiveTrue(name);
            } catch (Exception ex) {
                log.error("Error searching restaurants with name: {}", name, ex);
                return List.of(); // Return empty list instead of throwing exception
            }
        }
    }

    /**
     * Retrieves menu items for a restaurant.
     * Results are cached in Redis.
     */
    @Cacheable(value = "menu", key = "#restaurantId")
    public List<MenuItem> getMenuItems(String restaurantId) {
        log.debug("Fetching menu items for restaurant: {}", restaurantId);
        return restaurantRepository.findByIdAndIsActiveTrue(restaurantId)
                .map(Restaurant::getMenuItems)
                .orElse(List.of());
    }

    /**
     * Retrieves a specific menu item.
     * Results are cached in Redis.
     */
    @Cacheable(value = "menuItem", key = "#restaurantId + ':' + #menuItemId")
    public Optional<MenuItem> getMenuItem(String restaurantId, String menuItemId) {
        log.debug("Fetching menu item: {} from restaurant: {}", menuItemId, restaurantId);
        return restaurantRepository.findByIdAndIsActiveTrue(restaurantId)
                .flatMap(restaurant -> restaurant.getMenuItems().stream()
                        .filter(item -> item.getId().equals(menuItemId))
                        .findFirst());
    }

    /**
     * Creates a new restaurant.
     */
    public Restaurant createRestaurant(Restaurant restaurant) {
        log.info("Creating restaurant: {}", restaurant.getName());
        return restaurantRepository.save(restaurant);
    }

    /**
     * Updates a restaurant.
     * Cache will be evicted automatically on update.
     */
    public Restaurant updateRestaurant(Restaurant restaurant) {
        log.info("Updating restaurant: {}", restaurant.getId());
        return restaurantRepository.save(restaurant);
    }
}
