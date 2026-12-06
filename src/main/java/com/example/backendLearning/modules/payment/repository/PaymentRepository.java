package com.example.backendLearning.modules.payment.repository;

import com.example.backendLearning.modules.payment.entity.Payment;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long>, JpaSpecificationExecutor<Payment> {

    @EntityGraph(attributePaths = {"invoice", "invoice.customer"})
    Optional<Payment> findById(Long id);

    @EntityGraph(attributePaths = {"invoice", "invoice.customer"})
    Optional<Payment> findByTransactionRef(String transactionRef);

    Optional<Payment> findByInvoiceIdAndIdempotencyKey(Long invoiceId, UUID idempotencyKey);

    @Query("SELECT p.invoice.id FROM Payment p WHERE p.id = :id")
    Optional<Long> findInvoiceIdByPaymentId(@Param("id") Long id);

    @EntityGraph(attributePaths = {"invoice", "invoice.customer"})
    @Override
    Page<Payment> findAll(Specification<Payment> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"invoice", "invoice.customer"})
    @Override
    Page<Payment> findAll(Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.invoice.id = :invoiceId AND p.status = :status")
    BigDecimal sumAmountByInvoiceIdAndStatus(@Param("invoiceId") Long invoiceId, @Param("status") PaymentStatus status);

    // Keyset cursor query fetching invoice and customer to prevent N+1 queries
    @Query("SELECT p FROM Payment p JOIN FETCH p.invoice i JOIN FETCH i.customer WHERE (:cursorId IS NULL OR p.id > :cursorId) ORDER BY p.id ASC")
    List<Payment> findNextPaymentsByCursor(@Param("cursorId") Long cursorId, Pageable pageable);
}
