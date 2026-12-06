package com.example.backendLearning.modules.payment.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface PaymentService {

    PaymentResponse processPayment(PaymentRequest request);

    PaymentResponse getPaymentById(Long id);

    PaymentResponse getPaymentByTransactionRef(String transactionRef);

    PageResponse<PaymentResponse> getAllPaymentsPaged(
            String search,
            Long invoiceId,
            String transactionRef,
            PaymentMethod paymentMethod,
            PaymentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable);

    SliceResponse<PaymentResponse> getAllPaymentsSliced(Pageable pageable);

    CursorResponse<PaymentResponse> getAllPaymentsByCursor(Long cursorId, int limit);

    PaymentResponse refundPayment(Long id, String reason);
}
