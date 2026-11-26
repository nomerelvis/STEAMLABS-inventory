package com.ims.stockmanagement.loans;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from Loan l where l.id = :id")
    Optional<Loan> lockById(@Param("id") Long id);
    Page<Loan> findAllByOrderByIssuedAtDesc(Pageable pageable);
    Page<Loan> findByStatusInOrderByDueAtAsc(List<LoanStatus> statuses, Pageable pageable);
    boolean existsByAssetUnitIdAndStatusIn(Long assetUnitId, List<LoanStatus> statuses);
    long countByStatus(LoanStatus status);
    List<Loan> findByStatusInAndDueAtBefore(List<LoanStatus> statuses, Instant dueAt);
    boolean existsByEventIdAndStatusIn(Long eventId, List<LoanStatus> statuses);
}
