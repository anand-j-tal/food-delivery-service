package com.swifteats.order.repository;

import com.swifteats.order.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for OutboxEvent entity.
 * Used for Transactional Outbox pattern implementation.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
    List<OutboxEvent> findByStatusOrderByCreatedAtAsc(OutboxEvent.EventStatus status);

    @Modifying
    @Query("UPDATE OutboxEvent e SET e.status = :status, e.publishedAt = :publishedAt WHERE e.id = :id")
    void updateStatus(@Param("id") String id, 
                     @Param("status") OutboxEvent.EventStatus status, 
                     @Param("publishedAt") LocalDateTime publishedAt);
}
