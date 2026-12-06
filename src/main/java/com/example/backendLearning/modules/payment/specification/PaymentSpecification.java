package com.example.backendLearning.modules.payment.specification;

import com.example.backendLearning.modules.payment.entity.Payment;
import com.example.backendLearning.modules.payment.entity.PaymentMethod;
import com.example.backendLearning.modules.payment.entity.PaymentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class PaymentSpecification {

    public static Specification<Payment> filter(
            String search,
            Long invoiceId,
            String transactionRef,
            PaymentMethod paymentMethod,
            PaymentStatus status,
            Instant fromDate,
            Instant toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Universal search across transactionRef, notes, invoice number, and customer name/email
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate txnMatch = cb.like(cb.lower(root.get("transactionRef")), searchPattern);
                Predicate notesMatch = cb.like(cb.lower(root.get("notes")), searchPattern);
                Predicate invNum = cb.like(cb.lower(root.get("invoice").get("invoiceNumber")), searchPattern);
                Predicate custEmail = cb.like(cb.lower(root.get("invoice").get("customer").get("email")), searchPattern);
                predicates.add(cb.or(txnMatch, notesMatch, invNum, custEmail));
            }

            if (invoiceId != null) {
                predicates.add(cb.equal(root.get("invoice").get("id"), invoiceId));
            }

            if (transactionRef != null && !transactionRef.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("transactionRef")), "%" + transactionRef.trim().toLowerCase() + "%"));
            }

            if (paymentMethod != null) {
                predicates.add(cb.equal(root.get("paymentMethod"), paymentMethod));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("paymentDate"), fromDate));
            }

            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("paymentDate"), toDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
