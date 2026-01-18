package com.swifteats.order.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.swifteats.order.entity.OutboxEvent;
import com.swifteats.order.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service for publishing outbox events to RabbitMQ.
 * Implements Transactional Outbox pattern with scheduled polling.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxEventPublisher {
    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Value("${outbox.polling.batch-size:10}")
    private int batchSize;

    /**
     * Polls pending outbox events and publishes them to RabbitMQ.
     * Runs every 5 seconds (configurable via outbox.polling.interval-ms).
     */
    @Scheduled(fixedDelayString = "${outbox.polling.interval-ms:5000}")
    @Transactional
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepository
                .findByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus.PENDING);

        if (pendingEvents.isEmpty()) {
            return;
        }

        int published = 0;
        for (OutboxEvent event : pendingEvents) {
            if (published >= batchSize) {
                break;
            }

            try {
                publishEvent(event);
                outboxEventRepository.updateStatus(
                        event.getId(),
                        OutboxEvent.EventStatus.PUBLISHED,
                        LocalDateTime.now());
                published++;
                log.debug("Published outbox event: {}", event.getId());
            } catch (Exception e) {
                log.error("Failed to publish outbox event: {}", event.getId(), e);
                // Event remains in PENDING status for retry
            }
        }

        if (published > 0) {
            log.info("Published {} outbox events", published);
        }
    }

    private void publishEvent(OutboxEvent event) {
        String routingKey = getRoutingKey(event.getEventType());
        String exchange = getExchange(event.getEventType());

        rabbitTemplate.convertAndSend(exchange, routingKey, event.getPayload());
    }

    private String getExchange(String eventType) {
        return switch (eventType) {
            case "OrderCreated", "OrderStatusUpdated" -> "order.exchange";
            default -> "default.exchange";
        };
    }

    private String getRoutingKey(String eventType) {
        return switch (eventType) {
            case "OrderCreated" -> "order.created";
            case "OrderStatusUpdated" -> "order.status.updated";
            default -> "event.default";
        };
    }
}
