package com.swifteats.order.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Outbox event entity for Transactional Outbox pattern.
 * Ensures reliable message publishing to RabbitMQ by storing events
 * in the same database transaction as the business data.
 */
@Entity
@Table(name = "outbox_events", indexes = {
    @Index(name = "idx_outbox_status_created", columnList = "status,createdAt")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String aggregateId; // Order ID

    @Column(nullable = false)
    private String eventType; // e.g., "OrderCreated", "OrderStatusUpdated"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload; // JSON serialized event

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private EventStatus status = EventStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime publishedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum EventStatus {
        PENDING,
        PUBLISHED,
        FAILED
    }
}
