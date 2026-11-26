package com.ims.stockmanagement.events;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<InventoryEvent, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from InventoryEvent e where e.id = :id")
    Optional<InventoryEvent> lockById(@Param("id") Long id);
    Page<InventoryEvent> findAllByOrderByStartsAtDesc(Pageable pageable);
    long countByStatusAndStartsAtAfter(EventStatus status, java.time.Instant startsAt);
}
