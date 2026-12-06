package com.example.backendLearning.modules.appointment.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.appointment.dto.AppointmentPatchRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import org.springframework.data.domain.Pageable;

import java.time.Instant;

public interface AppointmentService {

    AppointmentResponse createAppointment(AppointmentRequest request);

    AppointmentResponse getAppointmentById(Long id);

    PageResponse<AppointmentResponse> getAllAppointmentsPaged(
            String search,
            Long customerId,
            String customerEmail,
            AppointmentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable);

    SliceResponse<AppointmentResponse> getAllAppointmentsSliced(Pageable pageable);

    CursorResponse<AppointmentResponse> getAllAppointmentsByCursor(Long cursorId, int limit);

    AppointmentResponse updateAppointment(Long id, AppointmentRequest request);

    AppointmentResponse patchAppointment(Long id, AppointmentPatchRequest request);

    void deleteAppointment(Long id);
}
