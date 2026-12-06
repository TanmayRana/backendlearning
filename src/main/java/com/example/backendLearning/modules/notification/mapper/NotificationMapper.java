package com.example.backendLearning.modules.notification.mapper;

import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.notification.dto.NotificationRequest;
import com.example.backendLearning.modules.notification.dto.NotificationResponse;
import com.example.backendLearning.modules.notification.entity.Notification;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class NotificationMapper {

    public Notification toEntity(NotificationRequest request, Customer customer) {
        if (request == null) {
            return null;
        }
        return Notification.builder()
                .customer(customer)
                .recipient(request.getRecipient().trim())
                .channel(request.getChannel())
                .subject(request.getSubject().trim())
                .content(request.getContent().trim())
                .status(NotificationStatus.SENT)
                .sentAt(Instant.now())
                .build();
    }

    public NotificationResponse toResponse(Notification notification) {
        if (notification == null) {
            return null;
        }

        Customer customer = notification.getCustomer();
        Long customerId = customer != null ? customer.getId() : null;
        String customerName = customer != null ? customer.getFirstName() + " " + customer.getLastName() : null;

        return NotificationResponse.builder()
                .id(notification.getId())
                .customerId(customerId)
                .customerName(customerName)
                .recipient(notification.getRecipient())
                .channel(notification.getChannel())
                .subject(notification.getSubject())
                .content(notification.getContent())
                .status(notification.getStatus())
                .sentAt(notification.getSentAt())
                .readAt(notification.getReadAt())
                .failureReason(notification.getFailureReason())
                .createdAt(notification.getCreatedAt())
                .updatedAt(notification.getUpdatedAt())
                .build();
    }
}
