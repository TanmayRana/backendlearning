package com.example.backendLearning.modules.appointment.mapper;

import com.example.backendLearning.modules.appointment.dto.AppointmentPatchRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.Appointment;
import com.example.backendLearning.modules.customer.entity.Customer;
import org.springframework.stereotype.Component;

@Component
public class AppointmentMapper {

    public Appointment toEntity(AppointmentRequest request, Customer customer) {
        if (request == null) {
            return null;
        }
        return Appointment.builder()
                .customer(customer)
                .title(request.getTitle().trim())
                .notes(request.getNotes())
                .appointmentTime(request.getAppointmentTime())
                .status(request.getStatus())
                .build();
    }

    public AppointmentResponse toResponse(Appointment appointment) {
        if (appointment == null) {
            return null;
        }

        Customer customer = appointment.getCustomer();
        String customerName = customer != null ? customer.getFirstName() + " " + customer.getLastName() : null;
        String customerEmail = customer != null ? customer.getEmail() : null;
        Long customerId = customer != null ? customer.getId() : null;

        return AppointmentResponse.builder()
                .id(appointment.getId())
                .customerId(customerId)
                .customerName(customerName)
                .customerEmail(customerEmail)
                .title(appointment.getTitle())
                .notes(appointment.getNotes())
                .appointmentTime(appointment.getAppointmentTime())
                .status(appointment.getStatus())
                .createdAt(appointment.getCreatedAt())
                .updatedAt(appointment.getUpdatedAt())
                .build();
    }

    public void updateEntityFromRequest(AppointmentRequest request, Customer customer, Appointment appointment) {
        if (request == null || appointment == null) {
            return;
        }
        appointment.setCustomer(customer);
        appointment.setTitle(request.getTitle().trim());
        appointment.setNotes(request.getNotes());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setStatus(request.getStatus());
    }

    public void patchEntityFromRequest(AppointmentPatchRequest request, Customer customer, Appointment appointment) {
        if (request == null || appointment == null) {
            return;
        }
        if (customer != null) {
            appointment.setCustomer(customer);
        }
        if (request.getTitle() != null && !request.getTitle().trim().isEmpty()) {
            appointment.setTitle(request.getTitle().trim());
        }
        if (request.getNotes() != null) {
            appointment.setNotes(request.getNotes());
        }
        if (request.getAppointmentTime() != null) {
            appointment.setAppointmentTime(request.getAppointmentTime());
        }
        if (request.getStatus() != null) {
            appointment.setStatus(request.getStatus());
        }
    }
}
