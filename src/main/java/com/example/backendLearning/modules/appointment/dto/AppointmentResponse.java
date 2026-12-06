package com.example.backendLearning.modules.appointment.dto;

import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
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
public class AppointmentResponse {

    private Long id;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String title;
    private String notes;
    private Instant appointmentTime;
    private AppointmentStatus status;
    private Instant createdAt;
    private Instant updatedAt;
}
