package com.example.backendLearning.modules.payment.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.repository.InvoiceRepository;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.Payment;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import com.example.backendLearning.modules.payment.mapper.PaymentMapper;
import com.example.backendLearning.modules.payment.repository.PaymentRepository;
import com.example.backendLearning.modules.payment.service.PaymentService;
import com.example.backendLearning.modules.payment.specification.PaymentSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.example.backendLearning.config.redis.RedisConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentMapper paymentMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "transactionRef", "amount", "paymentDate", "status", "createdAt"
    );

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.PAYMENT_LIST_CACHE, allEntries = true),
            @CacheEvict(value = RedisConfig.INVOICE_CACHE, allEntries = true),
            @CacheEvict(value = RedisConfig.INVOICE_LIST_CACHE, allEntries = true)
    })
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment of {} for invoice ID: {}", request.getAmount(), request.getInvoiceId());

        Invoice invoice = invoiceRepository.findByIdForUpdate(request.getInvoiceId())
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", request.getInvoiceId()));

        UUID idempotencyKey = request.getIdempotencyKey();
        String requestHash = null;
        if (idempotencyKey != null) {
            requestHash = paymentRequestHash(request);
            Payment existing = paymentRepository.findByInvoiceIdAndIdempotencyKey(invoice.getId(), idempotencyKey)
                    .orElse(null);
            if (existing != null) {
                if (!requestHash.equals(existing.getRequestHash())) {
                    throw new DuplicateResourceException("Idempotency-Key already used for a different payment on this invoice");
                }
                return paymentMapper.toResponse(existing);
            }
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new IllegalArgumentException("Invoice is already fully paid");
        }
        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new IllegalArgumentException("Cannot make payments on a cancelled invoice");
        }

        BigDecimal alreadyPaidCompleted = paymentRepository.sumAmountByInvoiceIdAndStatus(
                invoice.getId(), PaymentStatus.COMPLETED);
        if (alreadyPaidCompleted == null) {
            alreadyPaidCompleted = BigDecimal.ZERO;
        }

        BigDecimal alreadyPaidSuccess = paymentRepository.sumAmountByInvoiceIdAndStatus(
                invoice.getId(), PaymentStatus.SUCCESS);
        if (alreadyPaidSuccess == null) {
            alreadyPaidSuccess = BigDecimal.ZERO;
        }

        BigDecimal alreadyPaid = alreadyPaidCompleted.add(alreadyPaidSuccess);

        BigDecimal remaining = invoice.getTotalAmount().subtract(alreadyPaid);

        if (request.getAmount().compareTo(remaining) > 0) {
            throw new IllegalArgumentException(String.format(
                    "Payment amount %s exceeds outstanding balance %s", request.getAmount(), remaining));
        }

        Payment payment = paymentMapper.toEntity(request, invoice);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setRequestHash(requestHash);
        Payment saved = paymentRepository.save(payment);

        // Check if full balance is now covered
        BigDecimal newTotalPaid = alreadyPaid.add(request.getAmount());
        if (newTotalPaid.compareTo(invoice.getTotalAmount()) >= 0) {
            invoice.setStatus(InvoiceStatus.PAID);
            invoiceRepository.save(invoice);
            log.info("Invoice ID: {} has been marked as PAID", invoice.getId());
        }

        log.info("Recorded payment ID: {} for invoice ID: {}", saved.getId(), invoice.getId());
        return paymentMapper.toResponse(saved);
    }

    private String paymentRequestHash(PaymentRequest request) {
        String content = request.getAmount().stripTrailingZeros().toPlainString() + "\n"
                + request.getPaymentMethod().name() + "\n"
                + (request.getNotes() == null ? "0" : "1" + request.getNotes());
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PAYMENT_CACHE, key = "#id")
    public PaymentResponse getPaymentById(Long id) {
        log.debug("Fetching payment by ID: {}", id);
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PAYMENT_CACHE, key = "'ref:' + #transactionRef")
    public PaymentResponse getPaymentByTransactionRef(String transactionRef) {
        log.debug("Fetching payment by transactionRef: {}", transactionRef);
        Payment payment = paymentRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "transactionRef", transactionRef));
        return paymentMapper.toResponse(payment);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PAYMENT_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#invoiceId ?: 0) + ':' + (#transactionRef ?: '') + ':' + (#paymentMethod ?: '') + ':' + (#status ?: '') + ':' + (#fromDate ?: '') + ':' + (#toDate ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<PaymentResponse> getAllPaymentsPaged(
            String search,
            Long invoiceId,
            String transactionRef,
            PaymentMethod paymentMethod,
            PaymentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());
        Specification<Payment> spec = PaymentSpecification.filter(
                search, invoiceId, transactionRef, paymentMethod, status, fromDate, toDate);
        Page<Payment> page = paymentRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(paymentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PAYMENT_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<PaymentResponse> getAllPaymentsSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Page<Payment> page = paymentRepository.findAll(pageable);
        return SliceResponse.from(page.map(paymentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PAYMENT_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<PaymentResponse> getAllPaymentsByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Payment> payments = paymentRepository.findNextPaymentsByCursor(cursorId, pageable);

        boolean hasNext = payments.size() > limit;
        List<Payment> resultList = hasNext ? payments.subList(0, limit) : payments;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<PaymentResponse> responseList = resultList.stream()
                .map(paymentMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.PAYMENT_CACHE, key = "#id"),
            evict = {
                    @CacheEvict(value = RedisConfig.PAYMENT_LIST_CACHE, allEntries = true),
                    @CacheEvict(value = RedisConfig.PAYMENT_CACHE, key = "'ref:' + #result.transactionRef"),
                    @CacheEvict(value = RedisConfig.INVOICE_CACHE, allEntries = true),
                    @CacheEvict(value = RedisConfig.INVOICE_LIST_CACHE, allEntries = true)
            }
    )
    public PaymentResponse refundPayment(Long id, String reason) {
        log.info("Refunding payment ID: {}", id);
        Long invoiceId = paymentRepository.findInvoiceIdByPaymentId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));
        Invoice invoice = invoiceRepository.findByIdForUpdate(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", invoiceId));
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", "id", id));

        if (payment.getStatus() != PaymentStatus.COMPLETED && payment.getStatus() != PaymentStatus.SUCCESS) {
            throw new IllegalArgumentException("Only completed payments can be refunded");
        }

        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setNotes(payment.getNotes() != null ? payment.getNotes() + " | Refund reason: " + reason : "Refund reason: " + reason);
        Payment updated = paymentRepository.save(payment);

        // Revert invoice status back to ISSUED if it was previously PAID
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            invoice.setStatus(InvoiceStatus.ISSUED);
            invoiceRepository.save(invoice);
            log.info("Invoice ID: {} status reverted to ISSUED due to refund", invoice.getId());
        }

        return paymentMapper.toResponse(updated);
    }

    private void validateSortProperties(Sort sort) {
        for (Sort.Order order : sort) {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new InvalidPaginationException("Invalid sorting field: " + order.getProperty()
                        + ". Allowed fields: " + ALLOWED_SORT_FIELDS);
            }
        }
    }
}
