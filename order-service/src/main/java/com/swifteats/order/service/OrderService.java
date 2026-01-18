package com.swifteats.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.swifteats.common.dto.OrderDTO;
import com.swifteats.common.events.OrderCreatedEvent;
import com.swifteats.common.events.OrderStatusUpdatedEvent;
import com.swifteats.order.entity.Order;
import com.swifteats.order.entity.OrderItem;
import com.swifteats.order.entity.OutboxEvent;
import com.swifteats.order.repository.OrderRepository;
import com.swifteats.order.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service class for order management operations.
 * Implements business logic for order creation, status updates, and event publishing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    /**
     * Creates a new order and publishes OrderCreatedEvent using Transactional Outbox pattern.
     * 
     * @param orderDTO Order data transfer object
     * @return Created order entity
     */
    @Transactional
    public Order createOrder(OrderDTO orderDTO) {
        log.info("Creating order for customer: {}", orderDTO.getCustomerId());

        // Build order entity
        Order order = Order.builder()
                .customerId(orderDTO.getCustomerId())
                .restaurantId(orderDTO.getRestaurantId())
                .totalAmount(orderDTO.getTotalAmount())
                .deliveryAddress(orderDTO.getDeliveryAddress())
                .status(Order.OrderStatus.PENDING)
                .build();

        // Add order items - use final reference for lambda
        final Order orderRef = order;
        order.setItems(orderDTO.getItems().stream()
                .map(itemDTO -> OrderItem.builder()
                        .order(orderRef)
                        .menuItemId(itemDTO.getMenuItemId())
                        .name(itemDTO.getName())
                        .quantity(itemDTO.getQuantity())
                        .price(itemDTO.getPrice())
                        .build())
                .collect(Collectors.toList()));

        // Save order (this will trigger PrePersist)
        order = orderRepository.save(order);

        // Process payment (non-blocking, will buffer in RabbitMQ if payment service is down)
        try {
            paymentService.processPayment(order.getId(), order.getTotalAmount());
            order.setStatus(Order.OrderStatus.CONFIRMED);
            order = orderRepository.save(order);
        } catch (Exception e) {
            log.warn("Payment processing failed, order will be processed asynchronously: {}", e.getMessage());
            // Order remains in PENDING status, will be retried
        }

        // Create outbox event for OrderCreated
        createOutboxEvent(order, "OrderCreated", buildOrderCreatedEvent(order));

        // Create outbox event for status update if confirmed
        if (order.getStatus() == Order.OrderStatus.CONFIRMED) {
            createOutboxEvent(order, "OrderStatusUpdated", buildOrderStatusUpdatedEvent(order, 
                    Order.OrderStatus.PENDING.name(), Order.OrderStatus.CONFIRMED.name()));
        }

        log.info("Order created successfully: {}", order.getId());
        return order;
    }

    /**
     * Updates order status and publishes OrderStatusUpdatedEvent.
     * 
     * @param orderId Order ID
     * @param newStatus New status
     * @return Updated order
     */
    @Transactional
    public Order updateOrderStatus(String orderId, Order.OrderStatus newStatus) {
        log.info("Updating order {} status to {}", orderId, newStatus);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        Order.OrderStatus previousStatus = order.getStatus();
        order.setStatus(newStatus);
        order = orderRepository.save(order);

        // Create outbox event
        createOutboxEvent(order, "OrderStatusUpdated", 
                buildOrderStatusUpdatedEvent(order, previousStatus.name(), newStatus.name()));

        log.info("Order status updated: {} -> {}", previousStatus, newStatus);
        return order;
    }

    /**
     * Assigns a driver to an order.
     * 
     * @param orderId Order ID
     * @param driverId Driver ID
     * @return Updated order
     */
    @Transactional
    public Order assignDriver(String orderId, String driverId) {
        log.info("Assigning driver {} to order {}", driverId, orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));

        order.setDriverId(driverId);
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        order = orderRepository.save(order);

        // Create outbox event
        createOutboxEvent(order, "OrderStatusUpdated", 
                buildOrderStatusUpdatedEvent(order, Order.OrderStatus.READY_FOR_PICKUP.name(), 
                        Order.OrderStatus.OUT_FOR_DELIVERY.name()));

        return order;
    }

    private void createOutboxEvent(Order order, String eventType, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateId(order.getId())
                    .eventType(eventType)
                    .payload(payload)
                    .status(OutboxEvent.EventStatus.PENDING)
                    .build();
            outboxEventRepository.save(outboxEvent);
            log.debug("Created outbox event: {} for order: {}", eventType, order.getId());
        } catch (Exception e) {
            log.error("Failed to create outbox event for order: {}", order.getId(), e);
            throw new RuntimeException("Failed to create outbox event", e);
        }
    }

    private OrderCreatedEvent buildOrderCreatedEvent(Order order) {
        return OrderCreatedEvent.builder()
                .orderId(order.getId())
                .customerId(order.getCustomerId())
                .restaurantId(order.getRestaurantId())
                .items(order.getItems().stream()
                        .map(item -> OrderCreatedEvent.OrderItem.builder()
                                .menuItemId(item.getMenuItemId())
                                .name(item.getName())
                                .quantity(item.getQuantity())
                                .price(item.getPrice())
                                .build())
                        .collect(Collectors.toList()))
                .totalAmount(order.getTotalAmount())
                .deliveryAddress(order.getDeliveryAddress())
                .createdAt(order.getCreatedAt())
                .status(OrderCreatedEvent.OrderStatus.valueOf(order.getStatus().name()))
                .build();
    }

    private OrderStatusUpdatedEvent buildOrderStatusUpdatedEvent(Order order, String previousStatus, String newStatus) {
        return OrderStatusUpdatedEvent.builder()
                .orderId(order.getId())
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .updatedAt(order.getUpdatedAt())
                .driverId(order.getDriverId())
                .build();
    }

    /**
     * Retrieves an order by ID.
     */
    public Order getOrderById(String id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));
    }

    /**
     * Retrieves all orders for a customer.
     */
    public List<Order> getOrdersByCustomerId(String customerId) {
        return orderRepository.findByCustomerId(customerId);
    }

    /**
     * Retrieves all orders for a restaurant.
     */
    public List<Order> getOrdersByRestaurantId(String restaurantId) {
        return orderRepository.findByRestaurantId(restaurantId);
    }
}
