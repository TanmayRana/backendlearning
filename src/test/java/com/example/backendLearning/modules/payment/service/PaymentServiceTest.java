package com.example.backendLearning.modules.payment.service;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.entity.Customer;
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
import com.example.backendLearning.modules.payment.service.impl.PaymentServiceImpl;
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
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private InvoiceRepository invoiceRepository;

    @Spy
    private PaymentMapper paymentMapper;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    private Customer sampleCustomer;
    private Invoice sampleInvoice;
    private Payment samplePayment;
    private PaymentRequest paymentRequest;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder().id(1L).firstName("Peter").lastName("Parker").email("peter@bugle.com").build();

        sampleInvoice = Invoice.builder()
                .id(1L)
                .invoiceNumber("INV-SPIDER01")
                .customer(sampleCustomer)
                .totalAmount(new BigDecimal("500.00"))
                .status(InvoiceStatus.ISSUED)
                .build();

        samplePayment = Payment.builder()
                .id(1L)
                .transactionRef("TXN-1234567890AB")
                .invoice(sampleInvoice)
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.UPI)
                .status(PaymentStatus.COMPLETED)
                .paymentDate(Instant.now())
                .build();

        paymentRequest = PaymentRequest.builder()
                .invoiceId(1L)
                .amount(new BigDecimal("500.00"))
                .paymentMethod(PaymentMethod.UPI)
                .notes("Full settlement")
                .build();
    }

    @Test
    @DisplayName("Should process payment and automatically mark invoice as PAID")
    void shouldProcessPaymentAndMarkInvoicePaid() {
        when(invoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleInvoice));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(1L, PaymentStatus.COMPLETED))
                .thenReturn(BigDecimal.ZERO);
        when(paymentRepository.save(any(Payment.class))).thenReturn(samplePayment);

        PaymentResponse response = paymentService.processPayment(paymentRequest);

        assertThat(response).isNotNull();
        assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("500.00"));
        assertThat(sampleInvoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
        verify(invoiceRepository).save(sampleInvoice);
    }

    @Test
    @DisplayName("Should reject payment exceeding outstanding balance")
    void shouldRejectOverpayment() {
        when(invoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleInvoice));
        when(paymentRepository.sumAmountByInvoiceIdAndStatus(1L, PaymentStatus.COMPLETED))
                .thenReturn(new BigDecimal("400.00")); // Only 100 remaining
        paymentRequest.setAmount(new BigDecimal("200.00"));

        assertThatThrownBy(() -> paymentService.processPayment(paymentRequest))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("exceeds outstanding balance");
    }

    @Test
    @DisplayName("Should retrieve payment by transaction reference")
    void shouldGetPaymentByTransactionRef() {
        when(paymentRepository.findByTransactionRef("TXN-1234567890AB"))
                .thenReturn(Optional.of(samplePayment));

        PaymentResponse response = paymentService.getPaymentByTransactionRef("TXN-1234567890AB");

        assertThat(response).isNotNull();
        assertThat(response.getTransactionRef()).isEqualTo("TXN-1234567890AB");
    }

    @Test
    @DisplayName("Should return paged payments")
    void shouldReturnPagedPayments() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Payment> page = new PageImpl<>(List.of(samplePayment), pageable, 1);
        when(paymentRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        PageResponse<PaymentResponse> result = paymentService.getAllPaymentsPaged(
                null, 1L, null, PaymentMethod.UPI, PaymentStatus.COMPLETED, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should refund completed payment and revert invoice to ISSUED")
    void shouldRefundPayment() {
        sampleInvoice.setStatus(InvoiceStatus.PAID);
        when(paymentRepository.findInvoiceIdByPaymentId(1L)).thenReturn(Optional.of(1L));
        when(invoiceRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(sampleInvoice));
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(samplePayment));
        when(paymentRepository.save(any(Payment.class))).thenReturn(samplePayment);

        PaymentResponse response = paymentService.refundPayment(1L, "Double charge");

        assertThat(samplePayment.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
        assertThat(sampleInvoice.getStatus()).isEqualTo(InvoiceStatus.ISSUED);
    }
}
