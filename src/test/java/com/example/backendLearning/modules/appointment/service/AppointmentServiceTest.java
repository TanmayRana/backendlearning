package com.example.backendLearning.modules.appointment.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.Appointment;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import com.example.backendLearning.modules.appointment.mapper.AppointmentMapper;
import com.example.backendLearning.modules.appointment.repository.AppointmentRepository;
import com.example.backendLearning.modules.appointment.service.impl.AppointmentServiceImpl;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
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
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Spy
    private AppointmentMapper appointmentMapper;

    @InjectMocks
    private AppointmentServiceImpl appointmentService;

    private Customer sampleCustomer;
    private Appointment sampleAppointment;
    private AppointmentRequest appointmentRequest;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder()
                .id(1L)
                .firstName("Sarah")
                .lastName("Connor")
                .email("sarah@example.com")
                .build();

        Instant futureTime = Instant.now().plus(2, ChronoUnit.DAYS);

        sampleAppointment = Appointment.builder()
                .id(1L)
                .customer(sampleCustomer)
                .title("Strategy Consultation")
                .notes("Discuss Q3 goals")
                .appointmentTime(futureTime)
                .status(AppointmentStatus.SCHEDULED)
                .build();

        appointmentRequest = AppointmentRequest.builder()
                .customerId(1L)
                .title("Strategy Consultation")
                .notes("Discuss Q3 goals")
                .appointmentTime(futureTime)
                .status(AppointmentStatus.SCHEDULED)
                .build();
    }

    @Test
    @DisplayName("Should schedule appointment when customer exists")
    void shouldCreateAppointment() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(sampleAppointment);

        AppointmentResponse response = appointmentService.createAppointment(appointmentRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getCustomerEmail()).isEqualTo("sarah@example.com");
        verify(appointmentRepository).save(any(Appointment.class));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when scheduling for nonexistent customer")
    void shouldThrowWhenCustomerNotFound() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());
        appointmentRequest.setCustomerId(999L);

        assertThatThrownBy(() -> appointmentService.createAppointment(appointmentRequest))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
    }

    @Test
    @DisplayName("Should retrieve appointment by ID")
    void shouldGetAppointmentById() {
        when(appointmentRepository.findById(1L)).thenReturn(Optional.of(sampleAppointment));

        AppointmentResponse response = appointmentService.getAppointmentById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getTitle()).isEqualTo("Strategy Consultation");
    }

    @Test
    @DisplayName("Should return paged appointments with specification filter")
    void shouldReturnPagedAppointments() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Appointment> page = new PageImpl<>(List.of(sampleAppointment), pageable, 1);
        when(appointmentRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        PageResponse<AppointmentResponse> result = appointmentService.getAllAppointmentsPaged(
                null, 1L, null, AppointmentStatus.SCHEDULED, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should return cursor-based pagination for appointments")
    void shouldReturnCursorPagedAppointments() {
        when(appointmentRepository.findNextAppointmentsByCursor(eq(null), any(Pageable.class)))
                .thenReturn(List.of(sampleAppointment));

        CursorResponse<AppointmentResponse> result = appointmentService.getAllAppointmentsByCursor(null, 10);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.isHasNext()).isFalse();
    }
}
