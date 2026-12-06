package com.example.backendLearning.modules.notification.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.notification.dto.NotificationRequest;
import com.example.backendLearning.modules.notification.dto.NotificationResponse;
import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface NotificationService {

    NotificationResponse sendNotification(NotificationRequest request);

    NotificationResponse getNotificationById(Long id);

    PageResponse<NotificationResponse> getAllNotificationsPaged(
            String search,
            Long customerId,
            String recipient,
            NotificationChannel channel,
            NotificationStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable);

    SliceResponse<NotificationResponse> getAllNotificationsSliced(Pageable pageable);

    CursorResponse<NotificationResponse> getAllNotificationsByCursor(Long cursorId, int limit);

    NotificationResponse markAsRead(Long id);

    void deleteNotification(Long id);
}
