package com.example.backendLearning.modules.appointment.controller;

import com.example.backendLearning.common.api.ApiResponse;
import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.appointment.dto.AppointmentPatchRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import com.example.backendLearning.modules.appointment.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/v1/appointments")
@RequiredArgsConstructor
@Tag(name = "Appointment Management", description = "REST APIs for scheduling and managing customer appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    @PostMapping
    @Operation(summary = "Create appointment", description = "Schedules a new appointment linked to an existing customer")
    public ResponseEntity<ApiResponse<AppointmentResponse>> createAppointment(
            @Valid @RequestBody AppointmentRequest request) {
        AppointmentResponse response = appointmentService.createAppointment(request);
        return new ResponseEntity<>(ApiResponse.created("Appointment scheduled successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get appointment by ID", description = "Retrieves appointment details along with linked customer info")
    public ResponseEntity<ApiResponse<AppointmentResponse>> getAppointmentById(@PathVariable Long id) {
        AppointmentResponse response = appointmentService.getAppointmentById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get all appointments (Offset Pagination)", description = "Searches appointments with universal search keyword, date range, customer, and status filters")
    public ResponseEntity<ApiResponse<PageResponse<AppointmentResponse>>> getAllAppointmentsPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long customerId,
            @RequestParam(required = false) String customerEmail,
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant toDate,
            @PageableDefault(page = 0, size = 10, sort = "appointmentTime", direction = Sort.Direction.ASC) Pageable pageable) {

        PageResponse<AppointmentResponse> response = appointmentService.getAllAppointmentsPaged(
                search, customerId, customerEmail, status, fromDate, toDate, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/sliced")
    @Operation(summary = "Get all appointments (Slice Pagination)", description = "Fetches sliced appointments without count overhead")
    public ResponseEntity<ApiResponse<SliceResponse<AppointmentResponse>>> getAllAppointmentsSliced(
            @PageableDefault(page = 0, size = 10, sort = "appointmentTime", direction = Sort.Direction.ASC) Pageable pageable) {

        SliceResponse<AppointmentResponse> response = appointmentService.getAllAppointmentsSliced(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/cursor")
    @Operation(summary = "Get all appointments (Cursor Pagination)", description = "Indexed keyset cursor pagination for high-throughput appointment timelines")
    public ResponseEntity<ApiResponse<CursorResponse<AppointmentResponse>>> getAllAppointmentsByCursor(
            @RequestParam(required = false) Long cursorId,
            @RequestParam(defaultValue = "10") int limit) {

        CursorResponse<AppointmentResponse> response = appointmentService.getAllAppointmentsByCursor(cursorId, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Full update appointment", description = "Replaces existing appointment record")
    public ResponseEntity<ApiResponse<AppointmentResponse>> updateAppointment(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentRequest request) {

        AppointmentResponse response = appointmentService.updateAppointment(id, request);
        return ResponseEntity.ok(ApiResponse.success("Appointment updated successfully", response));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partial update appointment", description = "Selectively updates appointment fields (e.g., reschedule time or change status)")
    public ResponseEntity<ApiResponse<AppointmentResponse>> patchAppointment(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentPatchRequest request) {

        AppointmentResponse response = appointmentService.patchAppointment(id, request);
        return ResponseEntity.ok(ApiResponse.success("Appointment patched successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete appointment", description = "Cancels/removes appointment record by ID")
    public ResponseEntity<ApiResponse<Void>> deleteAppointment(@PathVariable Long id) {
        appointmentService.deleteAppointment(id);
        return ResponseEntity.ok(ApiResponse.noContent("Appointment deleted successfully"));
    }
}
