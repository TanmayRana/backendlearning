package com.example.backendLearning.modules.payment.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import com.example.backendLearning.modules.payment.service.PaymentService;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import com.example.backendLearning.config.ApiSecurityConfig;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private PaymentService paymentService;

    private PaymentResponse sampleResponse;
    private PaymentRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = PaymentResponse.builder()
                .id(1L)
                .transactionRef("TXN-ABC987654321")
                .invoiceId(20L)
                .invoiceNumber("INV-2026-001")
                .customerId(3L)
                .customerName("Barry Allen")
                .amount(new BigDecimal("150.00"))
                .paymentMethod(PaymentMethod.UPI)
                .status(PaymentStatus.COMPLETED)
                .paymentDate(Instant.now())
                .build();

        validRequest = PaymentRequest.builder()
                .invoiceId(20L)
                .amount(new BigDecimal("150.00"))
                .paymentMethod(PaymentMethod.UPI)
                .notes("Instant payment")
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/payments - success")
    void shouldProcessPayment() throws Exception {
        when(paymentService.processPayment(any(PaymentRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.transactionRef").value("TXN-ABC987654321"))
                .andExpect(jsonPath("$.data.amount").value(150.00));
    }

    @Test
    @DisplayName("POST /api/v1/payments - validation error on zero/negative amount")
    void shouldRejectInvalidAmount() throws Exception {
        validRequest.setAmount(BigDecimal.ZERO);

        mockMvc.perform(post("/api/v1/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.amount").exists());
    }

    @Test
    @DisplayName("GET /api/v1/payments/{id} - success")
    void shouldGetPaymentById() throws Exception {
        when(paymentService.getPaymentById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/payments/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/payments/txn/{transactionRef} - not found")
    void shouldReturn404WhenTxnNotFound() throws Exception {
        when(paymentService.getPaymentByTransactionRef("UNKNOWN-TXN"))
                .thenThrow(new ResourceNotFoundException("Payment", "transactionRef", "UNKNOWN-TXN"));

        mockMvc.perform(get("/api/v1/payments/txn/{transactionRef}", "UNKNOWN-TXN"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /api/v1/payments - paged")
    void shouldGetPagedPayments() throws Exception {
        PageResponse<PaymentResponse> page = PageResponse.<PaymentResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(paymentService.getAllPaymentsPaged(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/payments")
                        .param("invoiceId", "20")
                        .param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].transactionRef").value("TXN-ABC987654321"));
    }

    @Test
    @DisplayName("POST /api/v1/payments/{id}/refund - success")
    void shouldRefundPayment() throws Exception {
        sampleResponse.setStatus(PaymentStatus.REFUNDED);
        when(paymentService.refundPayment(eq(1L), any())).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/payments/{id}/refund", 1L)
                        .param("reason", "Accidental transfer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("REFUNDED"));
    }
}
