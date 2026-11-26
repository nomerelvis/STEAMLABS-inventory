package com.ims.stockmanagement.stock;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    Page<StockMovement> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<StockMovement> findAllByItemId(Long itemId, Pageable pageable);
    boolean existsByItemId(Long itemId);
}
