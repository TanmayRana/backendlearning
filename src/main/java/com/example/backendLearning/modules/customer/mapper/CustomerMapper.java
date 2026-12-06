package com.example.backendLearning.modules.customer.mapper;

import com.example.backendLearning.modules.customer.dto.CustomerPatchRequest;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class CustomerMapper {

    public Customer toEntity(CustomerRequest request) {
        if (request == null) {
            return null;
        }
        return Customer.builder()
                .firstName(request.getFirstName().trim())
                .lastName(request.getLastName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .phone(request.getPhone() != null ? request.getPhone().trim() : null)
                .status(request.getStatus())
                .build();
    }

    public CustomerResponse toResponse(Customer customer) {
        if (customer == null) {
            return null;
        }
        return CustomerResponse.builder()
                .id(customer.getId())
                .firstName(customer.getFirstName())
                .lastName(customer.getLastName())
                .fullName(customer.getFirstName() + " " + customer.getLastName())
                .email(customer.getEmail())
                .phone(customer.getPhone())
                .status(customer.getStatus())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }

    public void updateEntityFromRequest(CustomerRequest request, Customer customer) {
        if (request == null || customer == null) {
            return;
        }
        customer.setFirstName(request.getFirstName().trim());
        customer.setLastName(request.getLastName().trim());
        customer.setEmail(request.getEmail().trim().toLowerCase());
        customer.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        customer.setStatus(request.getStatus());
    }

    public void patchEntityFromRequest(CustomerPatchRequest request, Customer customer) {
        if (request == null || customer == null) {
            return;
        }
        if (request.getFirstName() != null && !request.getFirstName().trim().isEmpty()) {
            customer.setFirstName(request.getFirstName().trim());
        }
        if (request.getLastName() != null && !request.getLastName().trim().isEmpty()) {
            customer.setLastName(request.getLastName().trim());
        }
        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            customer.setEmail(request.getEmail().trim().toLowerCase());
        }
        if (request.getPhone() != null) {
            customer.setPhone(request.getPhone().trim());
        }
        if (request.getStatus() != null) {
            customer.setStatus(request.getStatus());
        }
    }
}
