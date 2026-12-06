package com.example.backendLearning.modules.appointment.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.appointment.dto.AppointmentPatchRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentRequest;
import com.example.backendLearning.modules.appointment.dto.AppointmentResponse;
import com.example.backendLearning.modules.appointment.entity.Appointment;
import com.example.backendLearning.modules.appointment.entity.AppointmentStatus;
import com.example.backendLearning.modules.appointment.mapper.AppointmentMapper;
import com.example.backendLearning.modules.appointment.repository.AppointmentRepository;
import com.example.backendLearning.modules.appointment.service.AppointmentService;
import com.example.backendLearning.modules.appointment.specification.AppointmentSpecification;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.example.backendLearning.config.redis.RedisConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final AppointmentMapper appointmentMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "title", "appointmentTime", "status", "createdAt"
    );

    @Override
    @Transactional
    @CacheEvict(value = RedisConfig.APPOINTMENT_LIST_CACHE, allEntries = true)
    public AppointmentResponse createAppointment(AppointmentRequest request) {
        log.info("Creating appointment for customer ID: {}", request.getCustomerId());
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        Appointment appointment = appointmentMapper.toEntity(request, customer);
        Appointment saved = appointmentRepository.save(appointment);
        log.info("Appointment created with ID: {}", saved.getId());
        return appointmentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.APPOINTMENT_CACHE, key = "#id")
    public AppointmentResponse getAppointmentById(Long id) {
        log.debug("Fetching appointment with ID: {}", id);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", id));
        return appointmentMapper.toResponse(appointment);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.APPOINTMENT_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#customerId ?: 0) + ':' + (#customerEmail ?: '') + ':' + (#status ?: '') + ':' + (#fromDate ?: '') + ':' + (#toDate ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<AppointmentResponse> getAllAppointmentsPaged(
            String search,
            Long customerId,
            String customerEmail,
            AppointmentStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());
        Specification<Appointment> spec = AppointmentSpecification.filter(
                search, customerId, customerEmail, status, fromDate, toDate);
        Page<Appointment> page = appointmentRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(appointmentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.APPOINTMENT_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<AppointmentResponse> getAllAppointmentsSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Slice<Appointment> slice = appointmentRepository.findAll(pageable);
        return SliceResponse.from(slice.map(appointmentMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.APPOINTMENT_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<AppointmentResponse> getAllAppointmentsByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Appointment> appointments = appointmentRepository.findNextAppointmentsByCursor(cursorId, pageable);

        boolean hasNext = appointments.size() > limit;
        List<Appointment> resultList = hasNext ? appointments.subList(0, limit) : appointments;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<AppointmentResponse> responseList = resultList.stream()
                .map(appointmentMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.APPOINTMENT_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.APPOINTMENT_LIST_CACHE, allEntries = true)
    )
    public AppointmentResponse updateAppointment(Long id, AppointmentRequest request) {
        log.info("Updating appointment with ID: {}", id);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", id));

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        appointmentMapper.updateEntityFromRequest(request, customer, appointment);
        Appointment updated = appointmentRepository.save(appointment);
        log.info("Appointment ID: {} updated successfully", id);
        return appointmentMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.APPOINTMENT_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.APPOINTMENT_LIST_CACHE, allEntries = true)
    )
    public AppointmentResponse patchAppointment(Long id, AppointmentPatchRequest request) {
        log.info("Patching appointment with ID: {}", id);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", id));

        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));
        }

        appointmentMapper.patchEntityFromRequest(request, customer, appointment);
        Appointment updated = appointmentRepository.save(appointment);
        log.info("Appointment ID: {} patched successfully", id);
        return appointmentMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.APPOINTMENT_CACHE, key = "#id"),
            @CacheEvict(value = RedisConfig.APPOINTMENT_LIST_CACHE, allEntries = true)
    })
    public void deleteAppointment(Long id) {
        log.info("Deleting appointment with ID: {}", id);
        Appointment appointment = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment", "id", id));
        appointmentRepository.delete(appointment);
        log.info("Appointment ID: {} deleted successfully", id);
    }

    private void validateSortProperties(Sort sort) {
        for (Sort.Order order : sort) {
            if (!ALLOWED_SORT_FIELDS.contains(order.getProperty())) {
                throw new InvalidPaginationException("Invalid sorting field: " + order.getProperty()
                        + ". Allowed fields: " + ALLOWED_SORT_FIELDS);
            }
        }
    }
}
