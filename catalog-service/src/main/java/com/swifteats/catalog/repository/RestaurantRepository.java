package com.swifteats.catalog.repository;

import com.swifteats.catalog.entity.Restaurant;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Restaurant entity.
 * Provides data access operations optimized for MongoDB.
 */
@Repository
public interface RestaurantRepository extends MongoRepository<Restaurant, String> {
    List<Restaurant> findByCityAndIsActiveTrue(String city);
    List<Restaurant> findByCuisineTypeAndIsActiveTrue(String cuisineType);
    Optional<Restaurant> findByIdAndIsActiveTrue(String id);
    
    @Query("{ 'name': { $regex: ?0, $options: 'i' }, 'isActive': true }")
    List<Restaurant> searchByName(String name);
    
    // Fallback method if regex fails
    List<Restaurant> findByNameContainingIgnoreCaseAndIsActiveTrue(String name);
}
