package com.example.backendLearning.modules.payment.mapper;

import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.payment.dto.PaymentRequest;
import com.example.backendLearning.modules.payment.dto.PaymentResponse;
import com.example.backendLearning.modules.payment.entity.Payment;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class PaymentMapper {

    public Payment toEntity(PaymentRequest request, Invoice invoice) {
        if (request == null) {
            return null;
        }
        return Payment.builder()
                .transactionRef("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase())
                .invoice(invoice)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.COMPLETED)
                .paymentDate(Instant.now())
                .notes(request.getNotes())
                .build();
    }

    public PaymentResponse toResponse(Payment payment) {
        if (payment == null) {
            return null;
        }

        Invoice invoice = payment.getInvoice();
        Long invoiceId = invoice != null ? invoice.getId() : null;
        String invoiceNumber = invoice != null ? invoice.getInvoiceNumber() : null;
        Long customerId = (invoice != null && invoice.getCustomer() != null) ? invoice.getCustomer().getId() : null;
        String customerName = (invoice != null && invoice.getCustomer() != null)
                ? invoice.getCustomer().getFirstName() + " " + invoice.getCustomer().getLastName() : null;

        return PaymentResponse.builder()
                .id(payment.getId())
                .transactionRef(payment.getTransactionRef())
                .invoiceId(invoiceId)
                .invoiceNumber(invoiceNumber)
                .customerId(customerId)
                .customerName(customerName)
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .paymentDate(payment.getPaymentDate())
                .notes(payment.getNotes())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
