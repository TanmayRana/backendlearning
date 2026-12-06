package com.example.backendLearning.modules.payment.controller;

import com.example.backendLearning.common.api.ApiResponse;
import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import com.example.backendLearning.modules.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Tag(name = "Payment Management", description = "REST APIs for processing payments, tracking transaction references, and refunds")
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    @Operation(summary = "Process payment", description = "Records a new payment against an invoice and updates invoice balance/status")
    public ResponseEntity<ApiResponse<PaymentResponse>> processPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) UUID idempotencyKey) {
        request.setIdempotencyKey(idempotencyKey);
        PaymentResponse response = paymentService.processPayment(request);
        return new ResponseEntity<>(ApiResponse.created("Payment processed successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get payment by ID", description = "Retrieves payment and invoice reference details by primary ID")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentById(@PathVariable Long id) {
        PaymentResponse response = paymentService.getPaymentById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/txn/{transactionRef}")
    @Operation(summary = "Get payment by transaction reference", description = "Retrieves payment info using unique transaction code")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPaymentByTransactionRef(@PathVariable String transactionRef) {
        PaymentResponse response = paymentService.getPaymentByTransactionRef(transactionRef);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get all payments (Offset Pagination)", description = "Searches payments with universal search keyword, invoice, method, date, status, and total count")
    public ResponseEntity<ApiResponse<PageResponse<PaymentResponse>>> getAllPaymentsPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long invoiceId,
            @RequestParam(required = false) String transactionRef,
            @RequestParam(required = false) PaymentMethod paymentMethod,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @PageableDefault(page = 0, size = 10, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {

        PageResponse<PaymentResponse> response = paymentService.getAllPaymentsPaged(
                search, invoiceId, transactionRef, paymentMethod, status, fromDate, toDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/sliced")
    @Operation(summary = "Get all payments (Slice Pagination)", description = "Fetches sliced payments without total count calculation")
    public ResponseEntity<ApiResponse<SliceResponse<PaymentResponse>>> getAllPaymentsSliced(
            @PageableDefault(page = 0, size = 10, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {

        SliceResponse<PaymentResponse> response = paymentService.getAllPaymentsSliced(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/cursor")
    @Operation(summary = "Get all payments (Cursor Pagination)", description = "High performance keyset cursor pagination for payment auditing")
    public ResponseEntity<ApiResponse<CursorResponse<PaymentResponse>>> getAllPaymentsByCursor(
            @RequestParam(required = false) Long cursorId,
            @RequestParam(defaultValue = "10") int limit) {

        CursorResponse<PaymentResponse> response = paymentService.getAllPaymentsByCursor(cursorId, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/{id}/refund")
    @Operation(summary = "Refund payment", description = "Issues a refund on a completed payment and adjusts invoice status")
    public ResponseEntity<ApiResponse<PaymentResponse>> refundPayment(
            @PathVariable Long id,
            @RequestParam(defaultValue = "Customer requested refund") String reason) {

        PaymentResponse response = paymentService.refundPayment(id, reason);
        return ResponseEntity.ok(ApiResponse.success("Payment refunded successfully", response));
    }
}
