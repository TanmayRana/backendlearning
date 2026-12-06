package com.example.backendLearning.modules.payment.service;

import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.repository.InvoiceRepository;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import com.example.backendLearning.modules.payment.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class PaymentConcurrencyTest {

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private CustomerRepository customerRepository;

    private Long invoiceId;

    @BeforeEach
    void createInvoice() {
        String reference = UUID.randomUUID().toString();
        Customer customer = customerRepository.save(Customer.builder()
                .firstName("Payment").lastName("Test").email(reference + "@example.test").build());
        invoiceId = invoiceRepository.save(Invoice.builder()
                .invoiceNumber(reference).customer(customer).status(InvoiceStatus.ISSUED)
                .dueDate(LocalDate.now().plusDays(1)).totalAmount(new BigDecimal("100.00")).build()).getId();
    }

    @Test
    void concurrentPaymentsCannotOverpayAnInvoice() throws Exception {
        List<Object> results = submitTogether(request("60", UUID.randomUUID()), request("60", UUID.randomUUID()));

        assertThat(results).filteredOn(PaymentResponse.class::isInstance).hasSize(1);
        assertThat(results).filteredOn(IllegalArgumentException.class::isInstance).hasSize(1);
        assertThat(paymentRepository.sumAmountByInvoiceIdAndStatus(invoiceId, PaymentStatus.COMPLETED))
                .isEqualByComparingTo("60");
    }

    @Test
    void concurrentRetriesReturnTheSamePaymentAndRejectDifferentPayloads() throws Exception {
        UUID key = UUID.randomUUID();
        List<Object> results = submitTogether(request("100", key), request("100.00", key));

        assertThat(results).allMatch(PaymentResponse.class::isInstance);
        assertThat(results).extracting(result -> ((PaymentResponse) result).getId()).containsOnly(
                ((PaymentResponse) results.get(0)).getId());
        assertThat(paymentRepository.sumAmountByInvoiceIdAndStatus(invoiceId, PaymentStatus.COMPLETED))
                .isEqualByComparingTo("100");
        assertThatThrownBy(() -> paymentService.processPayment(request("99", key)))
                .isInstanceOf(DuplicateResourceException.class);
    }

    private PaymentRequest request(String amount, UUID key) {
        return PaymentRequest.builder().invoiceId(invoiceId).amount(new BigDecimal(amount))
                .paymentMethod(PaymentMethod.UPI).idempotencyKey(key).build();
    }

    private List<Object> submitTogether(PaymentRequest first, PaymentRequest second) throws Exception {
        var executor = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var firstResult = executor.submit(paymentRequest(start, first));
            var secondResult = executor.submit(paymentRequest(start, second));
            start.countDown();
            List<Object> results = new java.util.ArrayList<>();
            for (var result : List.of(firstResult, secondResult)) {
                try {
                    results.add(result.get(10, TimeUnit.SECONDS));
                } catch (ExecutionException ex) {
                    results.add(ex.getCause());
                }
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<PaymentResponse> paymentRequest(CountDownLatch start, PaymentRequest request) {
        return () -> {
            start.await();
            return paymentService.processPayment(request);
        };
    }
}
