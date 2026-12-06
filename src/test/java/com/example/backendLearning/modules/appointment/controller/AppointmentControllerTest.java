package com.example.backendLearning.modules.appointment.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import com.example.backendLearning.modules.appointment.service.AppointmentService;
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
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AppointmentController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class AppointmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private AppointmentService appointmentService;

    private AppointmentResponse sampleResponse;
    private AppointmentRequest validRequest;

    @BeforeEach
    void setUp() {
        Instant futureTime = Instant.now().plus(2, ChronoUnit.DAYS);

        sampleResponse = AppointmentResponse.builder()
                .id(1L)
                .customerId(10L)
                .customerName("Bruce Wayne")
                .customerEmail("bruce@wayne.com")
                .title("Board Meeting")
                .appointmentTime(futureTime)
                .status(AppointmentStatus.SCHEDULED)
                .build();

        validRequest = AppointmentRequest.builder()
                .customerId(10L)
                .title("Board Meeting")
                .notes("Discuss Wayne Enterprises budget")
                .appointmentTime(futureTime)
                .status(AppointmentStatus.SCHEDULED)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/appointments - success")
    void shouldCreateAppointment() throws Exception {
        when(appointmentService.createAppointment(any(AppointmentRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("Board Meeting"))
                .andExpect(jsonPath("$.data.customerEmail").value("bruce@wayne.com"));
    }

    @Test
    @DisplayName("POST /api/v1/appointments - reject past date")
    void shouldRejectPastAppointmentDate() throws Exception {
        validRequest.setAppointmentTime(Instant.now().minus(1, ChronoUnit.DAYS));

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.appointmentTime").exists());
    }

    @Test
    @DisplayName("GET /api/v1/appointments/{id} - success")
    void shouldGetAppointmentById() throws Exception {
        when(appointmentService.getAppointmentById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/appointments/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/appointments/{id} - not found")
    void shouldReturn404WhenNotFound() throws Exception {
        when(appointmentService.getAppointmentById(99L))
                .thenThrow(new ResourceNotFoundException("Appointment", "id", 99L));

        mockMvc.perform(get("/api/v1/appointments/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /api/v1/appointments - paged")
    void shouldGetPagedAppointments() throws Exception {
        PageResponse<AppointmentResponse> page = PageResponse.<AppointmentResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(appointmentService.getAllAppointmentsPaged(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/appointments")
                        .param("customerId", "10")
                        .param("status", "SCHEDULED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].title").value("Board Meeting"));
    }

    @Test
    @DisplayName("DELETE /api/v1/appointments/{id} - success")
    void shouldDeleteAppointment() throws Exception {
        doNothing().when(appointmentService).deleteAppointment(1L);

        mockMvc.perform(delete("/api/v1/appointments/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
