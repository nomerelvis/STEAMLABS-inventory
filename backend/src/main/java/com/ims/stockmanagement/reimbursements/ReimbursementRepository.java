package com.ims.stockmanagement.reimbursements;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReimbursementRepository extends JpaRepository<Reimbursement, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Reimbursement r where r.id = :id")
    Optional<Reimbursement> lockById(@Param("id") Long id);
    Page<Reimbursement> findAllByOrderByRequestedAtDesc(Pageable pageable);
    Page<Reimbursement> findByStatusOrderByRequestedAtDesc(ReimbursementStatus status, Pageable pageable);
    Page<Reimbursement> findByEventIdOrderByRequestedAtDesc(Long eventId, Pageable pageable);
    Page<Reimbursement> findByStatusAndEventIdOrderByRequestedAtDesc(
            ReimbursementStatus status, Long eventId, Pageable pageable);
    long countByStatus(ReimbursementStatus status);
}
