package com.example.backendLearning.modules.appointment.specification;

import com.example.backendLearning.modules.appointment.entity.Appointment;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class AppointmentSpecification {

    public static Specification<Appointment> filter(
            String search,
            Long customerId,
            String customerEmail,
            AppointmentStatus status,
            Instant fromDate,
            Instant toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Universal search across title, notes, and customer email/names
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate titleMatch = cb.like(cb.lower(root.get("title")), searchPattern);
                Predicate notesMatch = cb.like(cb.lower(root.get("notes")), searchPattern);
                Predicate custEmail = cb.like(cb.lower(root.get("customer").get("email")), searchPattern);
                Predicate custFirst = cb.like(cb.lower(root.get("customer").get("firstName")), searchPattern);
                Predicate custLast = cb.like(cb.lower(root.get("customer").get("lastName")), searchPattern);
                predicates.add(cb.or(titleMatch, notesMatch, custEmail, custFirst, custLast));
            }

            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }

            if (customerEmail != null && !customerEmail.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("customer").get("email")), "%" + customerEmail.trim().toLowerCase() + "%"));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("appointmentTime"), fromDate));
            }

            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("appointmentTime"), toDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
