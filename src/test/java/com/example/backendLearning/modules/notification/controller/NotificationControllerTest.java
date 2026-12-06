package com.example.backendLearning.modules.notification.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.notification.dto.NotificationRequest;
import com.example.backendLearning.modules.notification.dto.NotificationResponse;
import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import com.example.backendLearning.modules.notification.service.NotificationService;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import com.example.backendLearning.config.ApiSecurityConfig;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificationController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class NotificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private NotificationService notificationService;

    private NotificationResponse sampleResponse;
    private NotificationRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = NotificationResponse.builder()
                .id(1L)
                .customerId(1L)
                .customerName("Steve Rogers")
                .recipient("steve@avengers.org")
                .channel(NotificationChannel.EMAIL)
                .subject("Mission Alert")
                .content("Assemble at headquarters.")
                .status(NotificationStatus.SENT)
                .sentAt(Instant.now())
                .build();

        validRequest = NotificationRequest.builder()
                .customerId(1L)
                .recipient("steve@avengers.org")
                .channel(NotificationChannel.EMAIL)
                .subject("Mission Alert")
                .content("Assemble at headquarters.")
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/notifications - success")
    void shouldSendNotification() throws Exception {
        when(notificationService.sendNotification(any(NotificationRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.channel").value("EMAIL"))
                .andExpect(jsonPath("$.data.subject").value("Mission Alert"));
    }

    @Test
    @DisplayName("POST /api/v1/notifications - validation error on blank subject")
    void shouldRejectBlankSubject() throws Exception {
        validRequest.setSubject("");

        mockMvc.perform(post("/api/v1/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.subject").exists());
    }

    @Test
    @DisplayName("GET /api/v1/notifications/{id} - success")
    void shouldGetNotificationById() throws Exception {
        when(notificationService.getNotificationById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/notifications/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/notifications/{id} - not found")
    void shouldReturn404WhenNotFound() throws Exception {
        when(notificationService.getNotificationById(99L))
                .thenThrow(new ResourceNotFoundException("Notification", "id", 99L));

        mockMvc.perform(get("/api/v1/notifications/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /api/v1/notifications - paged")
    void shouldGetPagedNotifications() throws Exception {
        PageResponse<NotificationResponse> page = PageResponse.<NotificationResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(notificationService.getAllNotificationsPaged(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/notifications")
                        .param("channel", "EMAIL")
                        .param("status", "SENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].subject").value("Mission Alert"));
    }

    @Test
    @DisplayName("PATCH /api/v1/notifications/{id}/read - success")
    void shouldMarkAsRead() throws Exception {
        sampleResponse.setStatus(NotificationStatus.READ);
        when(notificationService.markAsRead(1L)).thenReturn(sampleResponse);

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("READ"));
    }

    @Test
    @DisplayName("DELETE /api/v1/notifications/{id} - success")
    void shouldDeleteNotification() throws Exception {
        doNothing().when(notificationService).deleteNotification(1L);

        mockMvc.perform(delete("/api/v1/notifications/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
