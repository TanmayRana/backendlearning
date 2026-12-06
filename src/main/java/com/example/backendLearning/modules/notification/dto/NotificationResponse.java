package com.example.backendLearning.modules.notification.dto;

import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private Long id;
    private Long customerId;
    private String customerName;
    private String recipient;
    private NotificationChannel channel;
    private String subject;
    private String content;
    private NotificationStatus status;
    private Instant sentAt;
    private Instant readAt;
    private String failureReason;
    private Instant createdAt;
    private Instant updatedAt;
}
