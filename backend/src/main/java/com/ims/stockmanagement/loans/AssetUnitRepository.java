package com.ims.stockmanagement.loans;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssetUnitRepository extends JpaRepository<AssetUnit, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AssetUnit a where a.id = :id")
    Optional<AssetUnit> lockById(@Param("id") Long id);
}
