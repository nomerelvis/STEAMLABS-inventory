package com.ims.stockmanagement.events;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventEquipmentRepository extends JpaRepository<EventEquipment, Long> {
    List<EventEquipment> findByEventId(Long eventId);
    Optional<EventEquipment> findByEventIdAndItemId(Long eventId, Long itemId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ee from EventEquipment ee where ee.event.id = :eventId and ee.item.id = :itemId")
    Optional<EventEquipment> lockByEventAndItem(
            @Param("eventId") Long eventId, @Param("itemId") Long itemId);
    boolean existsByEventIdAndItemId(Long eventId, Long itemId);
}
