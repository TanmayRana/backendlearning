package com.example.backendLearning.modules.appointment.dto;

import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class AppointmentRequest {

    @NotNull(message = "Customer ID is mandatory")
    private Long customerId;

    @NotBlank(message = "Appointment title is mandatory")
    @Size(min = 3, max = 150, message = "Title must be between 3 and 150 characters")
    private String title;

    private String notes;

    @NotNull(message = "Appointment time is mandatory")
    @Future(message = "Appointment time must be in the future")
    private Instant appointmentTime;

    @NotNull(message = "Status is mandatory")
    private AppointmentStatus status;
}
