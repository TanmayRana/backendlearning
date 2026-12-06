package com.example.backendLearning.modules.invoice.specification;

import com.example.backendLearning.modules.invoice.entity.Invoice;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InvoiceSpecification {

    public static Specification<Invoice> filter(
            String search,
            String invoiceNumber,
            Long customerId,
            InvoiceStatus status,
            LocalDate dueFrom,
            LocalDate dueTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Universal search across invoiceNumber, customer name, customer email
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate numMatch = cb.like(cb.lower(root.get("invoiceNumber")), searchPattern);
                Predicate custEmail = cb.like(cb.lower(root.get("customer").get("email")), searchPattern);
                Predicate custFirst = cb.like(cb.lower(root.get("customer").get("firstName")), searchPattern);
                Predicate custLast = cb.like(cb.lower(root.get("customer").get("lastName")), searchPattern);
                predicates.add(cb.or(numMatch, custEmail, custFirst, custLast));
            }

            if (invoiceNumber != null && !invoiceNumber.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("invoiceNumber")), "%" + invoiceNumber.trim().toLowerCase() + "%"));
            }

            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (dueFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("dueDate"), dueFrom));
            }

            if (dueTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("dueDate"), dueTo));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
