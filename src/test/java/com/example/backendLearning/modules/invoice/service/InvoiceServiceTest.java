package com.example.backendLearning.modules.invoice.service;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.invoice.dto.InvoiceItemRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceResponse;
import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.mapper.InvoiceMapper;
import com.example.backendLearning.modules.invoice.repository.InvoiceRepository;
import com.example.backendLearning.modules.invoice.service.impl.InvoiceServiceImpl;
import com.example.backendLearning.modules.product.entity.Product;
import com.example.backendLearning.modules.product.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private ProductRepository productRepository;

    @Spy
    private InvoiceMapper invoiceMapper;

    @InjectMocks
    private InvoiceServiceImpl invoiceService;

    private Customer sampleCustomer;
    private Product sampleProduct;
    private Invoice sampleInvoice;
    private InvoiceRequest invoiceRequest;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder().id(1L).firstName("Clark").lastName("Kent").email("clark@dailyplanet.com").build();

        sampleProduct = Product.builder().id(2L).sku("CAM-01").name("Digital Camera").price(new BigDecimal("500.00")).stockQuantity(10).build();

        sampleInvoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-12345678")
                .customer(sampleCustomer)
                .subtotal(new BigDecimal("1000.00"))
                .tax(new BigDecimal("100.00"))
                .totalAmount(new BigDecimal("1100.00"))
                .status(InvoiceStatus.DRAFT)
                .dueDate(LocalDate.now().plusDays(15))
                .build();

        invoiceRequest = InvoiceRequest.builder()
                .customerId(1L)
                .dueDate(LocalDate.now().plusDays(15))
                .taxPercentage(new BigDecimal("10.00"))
                .items(List.of(InvoiceItemRequest.builder().productId(2L).quantity(2).build()))
                .build();
    }

    @Test
    @DisplayName("Should create invoice with calculated totals and tax")
    void shouldCreateInvoice() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(productRepository.findById(2L)).thenReturn(Optional.of(sampleProduct));
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> {
            Invoice inv = invocation.getArgument(0);
            inv.setId(1L);
            return inv;
        });

        InvoiceResponse response = invoiceService.createInvoice(invoiceRequest);

        assertThat(response).isNotNull();
        assertThat(response.getSubtotal()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(response.getTax()).isEqualByComparingTo(new BigDecimal("100.00"));
        assertThat(response.getTotalAmount()).isEqualByComparingTo(new BigDecimal("1100.00"));
        assertThat(response.getItems()).hasSize(1);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when product in item does not exist")
    void shouldThrowWhenProductNotFound() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(productRepository.findById(2L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> invoiceService.createInvoice(invoiceRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    @DisplayName("Should return paged invoices with specification")
    void shouldReturnPagedInvoices() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Invoice> page = new PageImpl<>(List.of(sampleInvoice), pageable, 1);
        when(invoiceRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        PageResponse<InvoiceResponse> result = invoiceService.getAllInvoicesPaged(
                null, "INV-12345678", 1L, InvoiceStatus.DRAFT, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should update invoice status")
    void shouldUpdateInvoiceStatus() {
        when(invoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleInvoice));
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(sampleInvoice);

        InvoiceResponse response = invoiceService.updateStatus(1L, InvoiceStatus.PAID);

        assertThat(response).isNotNull();
        assertThat(sampleInvoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    @DisplayName("Should delete invoice by ID")
    void shouldDeleteInvoice() {
        when(invoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleInvoice));

        invoiceService.deleteInvoice(1L);

        verify(invoiceRepository).delete(sampleInvoice);
    }
}
