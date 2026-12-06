package com.example.backendLearning.modules.invoice.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.invoice.dto.InvoiceItemRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceResponse;
import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.invoice.entity.InvoiceItem;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.mapper.InvoiceMapper;
import com.example.backendLearning.modules.invoice.repository.InvoiceRepository;
import com.example.backendLearning.modules.invoice.service.InvoiceService;
import com.example.backendLearning.modules.invoice.specification.InvoiceSpecification;
import com.example.backendLearning.modules.product.entity.Product;
import com.example.backendLearning.modules.product.repository.ProductRepository;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvoiceServiceImpl implements InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final InvoiceMapper invoiceMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "invoiceNumber", "totalAmount", "status", "dueDate", "createdAt"
    );

    @Override
    @Transactional
    @CacheEvict(value = RedisConfig.INVOICE_LIST_CACHE, allEntries = true)
    public InvoiceResponse createInvoice(InvoiceRequest request) {
        log.info("Creating invoice for customer ID: {}", request.getCustomerId());
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        Invoice invoice = Invoice.builder()
                .invoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase())
                .customer(customer)
                .dueDate(request.getDueDate())
                .status(request.getStatus() != null ? request.getStatus() : InvoiceStatus.DRAFT)
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (InvoiceItemRequest itemReq : request.getItems()) {
            Product product = productRepository.findById(itemReq.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", "id", itemReq.getProductId()));

            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(itemReq.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);

            InvoiceItem item = InvoiceItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(product.getPrice())
                    .quantity(itemReq.getQuantity())
                    .lineTotal(lineTotal)
                    .build();

            invoice.addItem(item);
        }

        BigDecimal taxPercentage = request.getTaxPercentage() != null ? request.getTaxPercentage() : BigDecimal.ZERO;
        BigDecimal tax = subtotal.multiply(taxPercentage).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(tax).setScale(2, RoundingMode.HALF_UP);

        invoice.setSubtotal(subtotal);
        invoice.setTax(tax);
        invoice.setTotalAmount(totalAmount);

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Invoice created with number: {} and ID: {}", saved.getInvoiceNumber(), saved.getId());
        return invoiceMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.INVOICE_CACHE, key = "#id")
    public InvoiceResponse getInvoiceById(Long id) {
        log.debug("Fetching invoice by ID: {}", id);
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", id));
        return invoiceMapper.toResponse(invoice);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.INVOICE_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#invoiceNumber ?: '') + ':' + (#customerId ?: 0) + ':' + (#status ?: '') + ':' + (#dueFrom ?: '') + ':' + (#dueTo ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<InvoiceResponse> getAllInvoicesPaged(
            String search,
            String invoiceNumber,
            Long customerId,
            InvoiceStatus status,
            LocalDate dueFrom,
            LocalDate dueTo,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());
        Specification<Invoice> spec = InvoiceSpecification.filter(search, invoiceNumber, customerId, status, dueFrom, dueTo);
        Page<Invoice> page = invoiceRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(invoiceMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.INVOICE_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<InvoiceResponse> getAllInvoicesSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Page<Invoice> page = invoiceRepository.findAll(pageable);
        return SliceResponse.from(page.map(invoiceMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.INVOICE_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<InvoiceResponse> getAllInvoicesByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Invoice> invoices = invoiceRepository.findNextInvoicesByCursor(cursorId, pageable);

        boolean hasNext = invoices.size() > limit;
        List<Invoice> resultList = hasNext ? invoices.subList(0, limit) : invoices;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<InvoiceResponse> responseList = resultList.stream()
                .map(invoiceMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.INVOICE_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.INVOICE_LIST_CACHE, allEntries = true)
    )
    public InvoiceResponse updateStatus(Long id, InvoiceStatus status) {
        log.info("Updating invoice ID: {} status to: {}", id, status);
        Invoice invoice = invoiceRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", id));

        invoice.setStatus(status);
        Invoice updated = invoiceRepository.save(invoice);
        return invoiceMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.INVOICE_CACHE, key = "#id"),
            @CacheEvict(value = RedisConfig.INVOICE_LIST_CACHE, allEntries = true)
    })
    public void deleteInvoice(Long id) {
        log.info("Deleting invoice with ID: {}", id);
        Invoice invoice = invoiceRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", "id", id));
        invoiceRepository.delete(invoice);
        log.info("Invoice ID: {} deleted", id);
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
