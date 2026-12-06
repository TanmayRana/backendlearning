package com.example.backendLearning.modules.notification.dto;

import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationRequest {

    @NotNull(message = "Customer ID is mandatory")
    private Long customerId;

    @NotBlank(message = "Recipient is mandatory")
    @Size(max = 150, message = "Recipient cannot exceed 150 characters")
    private String recipient;

    @NotNull(message = "Channel is mandatory")
    private NotificationChannel channel;

    @NotBlank(message = "Subject is mandatory")
    @Size(min = 2, max = 200, message = "Subject must be between 2 and 200 characters")
    private String subject;

    @NotBlank(message = "Content is mandatory")
    private String content;
}
