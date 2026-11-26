package com.ims.stockmanagement.catalog;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long> {
    Optional<Item> findBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCase(String sku);
    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
    @Query("""
            select i from Item i
            where i.active = true
              and (:search is null or lower(i.name) like lower(concat('%', :search, '%'))
                   or lower(i.sku) like lower(concat('%', :search, '%')))
            """)
    Page<Item> searchActive(@Param("search") String search, Pageable pageable);
    Page<Item> findByActiveTrue(Pageable pageable);
    List<Item> findByActiveTrue();
    long countByActiveTrue();
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Item i where i.id = :id")
    Optional<Item> lockById(@Param("id") Long id);
}
