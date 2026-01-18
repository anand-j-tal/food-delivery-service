package com.swifteats.order.repository;

import com.swifteats.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for Order entity.
 * Provides data access operations for orders.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, String> {
    List<Order> findByCustomerId(String customerId);
    List<Order> findByRestaurantId(String restaurantId);
    List<Order> findByStatus(Order.OrderStatus status);
    Optional<Order> findByIdAndCustomerId(String id, String customerId);
}
