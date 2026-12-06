package com.example.backendLearning.modules.customer.specification;

import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class CustomerSpecification {

    public static Specification<Customer> filter(
            String search,
            String name,
            String email,
            CustomerStatus status,
            Instant createdFrom,
            Instant createdTo) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Universal search across firstName, lastName, email, and phone
            if (search != null && !search.trim().isEmpty()) {
                String searchPattern = "%" + search.trim().toLowerCase() + "%";
                Predicate fn = cb.like(cb.lower(root.get("firstName")), searchPattern);
                Predicate ln = cb.like(cb.lower(root.get("lastName")), searchPattern);
                Predicate em = cb.like(cb.lower(root.get("email")), searchPattern);
                Predicate ph = cb.like(cb.lower(root.get("phone")), searchPattern);
                predicates.add(cb.or(fn, ln, em, ph));
            }

            if (name != null && !name.trim().isEmpty()) {
                String namePattern = "%" + name.trim().toLowerCase() + "%";
                Predicate firstNameMatch = cb.like(cb.lower(root.get("firstName")), namePattern);
                Predicate lastNameMatch = cb.like(cb.lower(root.get("lastName")), namePattern);
                predicates.add(cb.or(firstNameMatch, lastNameMatch));
            }

            if (email != null && !email.trim().isEmpty()) {
                predicates.add(cb.like(cb.lower(root.get("email")), "%" + email.trim().toLowerCase() + "%"));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (createdFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), createdFrom));
            }

            if (createdTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), createdTo));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
