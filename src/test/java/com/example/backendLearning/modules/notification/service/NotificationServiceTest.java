package com.example.backendLearning.modules.notification.service;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.notification.dto.NotificationRequest;
import com.example.backendLearning.modules.notification.dto.NotificationResponse;
import com.example.backendLearning.modules.notification.entity.Notification;
import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import com.example.backendLearning.modules.notification.mapper.NotificationMapper;
import com.example.backendLearning.modules.notification.repository.NotificationRepository;
import com.example.backendLearning.modules.notification.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Spy
    private NotificationMapper notificationMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    private Customer sampleCustomer;
    private Notification sampleNotification;
    private NotificationRequest notificationRequest;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder().id(1L).firstName("Tony").lastName("Stark").email("tony@stark.com").build();

        sampleNotification = Notification.builder()
                .id(1L)
                .customer(sampleCustomer)
                .recipient("tony@stark.com")
                .channel(NotificationChannel.EMAIL)
                .subject("Invoice Paid")
                .content("Your invoice INV-001 has been settled.")
                .status(NotificationStatus.SENT)
                .sentAt(Instant.now())
                .build();

        notificationRequest = NotificationRequest.builder()
                .customerId(1L)
                .recipient("tony@stark.com")
                .channel(NotificationChannel.EMAIL)
                .subject("Invoice Paid")
                .content("Your invoice INV-001 has been settled.")
                .build();
    }

    @Test
    @DisplayName("Should send notification when customer exists")
    void shouldSendNotification() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(notificationRepository.save(any(Notification.class))).thenReturn(sampleNotification);

        NotificationResponse response = notificationService.sendNotification(notificationRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        verify(notificationRepository).save(any(Notification.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when customer missing")
    void shouldThrowWhenCustomerMissing() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        notificationRequest.setCustomerId(999L);

        assertThatThrownBy(() -> notificationService.sendNotification(notificationRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
    }

    @Test
    @DisplayName("Should mark notification as read")
    void shouldMarkAsRead() {
        when(notificationRepository.findById(1L)).thenReturn(Optional.of(sampleNotification));
        when(notificationRepository.save(any(Notification.class))).thenReturn(sampleNotification);

        NotificationResponse response = notificationService.markAsRead(1L);

        assertThat(sampleNotification.getStatus()).isEqualTo(NotificationStatus.READ);
        assertThat(sampleNotification.getReadAt()).isNotNull();
    }

    @Test
    @DisplayName("Should return paged notifications")
    void shouldReturnPagedNotifications() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Notification> page = new PageImpl<>(List.of(sampleNotification), pageable, 1);
        when(notificationRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        PageResponse<NotificationResponse> result = notificationService.getAllNotificationsPaged(
                null, 1L, null, NotificationChannel.EMAIL, NotificationStatus.SENT, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }
}
