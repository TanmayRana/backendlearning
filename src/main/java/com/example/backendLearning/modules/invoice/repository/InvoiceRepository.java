package com.example.backendLearning.modules.invoice.repository;

import com.example.backendLearning.modules.invoice.entity.Invoice;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    Optional<Invoice> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"customer"})
    @Override
    Page<Invoice> findAll(Specification<Invoice> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"customer"})
    @Override
    Page<Invoice> findAll(Pageable pageable);

    // Keyset cursor query fetching customer to avoid N+1 queries
    @Query("SELECT i FROM Invoice i JOIN FETCH i.customer WHERE (:cursorId IS NULL OR i.id > :cursorId) ORDER BY i.id ASC")
    List<Invoice> findNextInvoicesByCursor(@Param("cursorId") Long cursorId, Pageable pageable);
}
