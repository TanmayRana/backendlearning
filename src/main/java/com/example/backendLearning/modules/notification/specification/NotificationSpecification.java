package com.example.backendLearning.modules.notification.specification;

import com.example.backendLearning.modules.notification.entity.Notification;
import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class NotificationSpecification {

    public static Specification<Notification> filter(
            String search,
            Long customerId,
            String recipient,
            NotificationChannel channel,
            NotificationStatus status,
            Instant fromDate,
            Instant toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Universal search across recipient, subject, content, and customer name
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate recMatch = cb.like(cb.lower(root.get("recipient")), searchPattern);
                Predicate subMatch = cb.like(cb.lower(root.get("subject")), searchPattern);
                Predicate conMatch = cb.like(cb.lower(root.get("content")), searchPattern);
                Predicate custName = cb.like(cb.lower(root.get("customer").get("firstName")), searchPattern);
                predicates.add(cb.or(recMatch, subMatch, conMatch, custName));
            }

            if (customerId != null) {
                predicates.add(cb.equal(root.get("customer").get("id"), customerId));
            }

            if (recipient != null && !recipient.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("recipient")), "%" + recipient.trim().toLowerCase() + "%"));
            }

            if (channel != null) {
                predicates.add(cb.equal(root.get("channel"), channel));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (fromDate != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), fromDate));
            }

            if (toDate != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), toDate));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
