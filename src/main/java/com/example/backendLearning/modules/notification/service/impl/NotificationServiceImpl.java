package com.example.backendLearning.modules.notification.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.notification.dto.NotificationRequest;
import com.example.backendLearning.modules.notification.dto.NotificationResponse;
import com.example.backendLearning.modules.notification.entity.Notification;
import com.example.backendLearning.modules.notification.entity.NotificationChannel;
import com.example.backendLearning.modules.notification.entity.NotificationStatus;
import com.example.backendLearning.modules.notification.mapper.NotificationMapper;
import com.example.backendLearning.modules.notification.repository.NotificationRepository;
import com.example.backendLearning.modules.notification.service.NotificationService;
import com.example.backendLearning.modules.notification.specification.NotificationSpecification;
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
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final CustomerRepository customerRepository;
    private final NotificationMapper notificationMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "recipient", "channel", "status", "sentAt", "createdAt"
    );

    @Override
    @Transactional
    @CacheEvict(value = RedisConfig.NOTIFICATION_LIST_CACHE, allEntries = true)
    public NotificationResponse sendNotification(NotificationRequest request) {
        log.info("Dispatching {} notification to {}", request.getChannel(), request.getRecipient());

        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", request.getCustomerId()));

        Notification notification = notificationMapper.toEntity(request, customer);
        Notification saved = notificationRepository.save(notification);
        log.info("Notification sent with ID: {}", saved.getId());
        return notificationMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.NOTIFICATION_CACHE, key = "#id")
    public NotificationResponse getNotificationById(Long id) {
        log.debug("Fetching notification by ID: {}", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.NOTIFICATION_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#customerId ?: 0) + ':' + (#recipient ?: '') + ':' + (#channel ?: '') + ':' + (#status ?: '') + ':' + (#fromDate ?: '') + ':' + (#toDate ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<NotificationResponse> getAllNotificationsPaged(
            String search,
            Long customerId,
            String recipient,
            NotificationChannel channel,
            NotificationStatus status,
            Instant fromDate,
            Instant toDate,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());
        Specification<Notification> spec = NotificationSpecification.filter(
                search, customerId, recipient, channel, status, fromDate, toDate);
        Page<Notification> page = notificationRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(notificationMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.NOTIFICATION_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<NotificationResponse> getAllNotificationsSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Page<Notification> page = notificationRepository.findAll(pageable);
        return SliceResponse.from(page.map(notificationMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.NOTIFICATION_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<NotificationResponse> getAllNotificationsByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Notification> notifications = notificationRepository.findNextNotificationsByCursor(cursorId, pageable);

        boolean hasNext = notifications.size() > limit;
        List<Notification> resultList = hasNext ? notifications.subList(0, limit) : notifications;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<NotificationResponse> responseList = resultList.stream()
                .map(notificationMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.NOTIFICATION_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.NOTIFICATION_LIST_CACHE, allEntries = true)
    )
    public NotificationResponse markAsRead(Long id) {
        log.info("Marking notification ID: {} as READ", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(Instant.now());
        Notification updated = notificationRepository.save(notification);
        return notificationMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.NOTIFICATION_CACHE, key = "#id"),
            @CacheEvict(value = RedisConfig.NOTIFICATION_LIST_CACHE, allEntries = true)
    })
    public void deleteNotification(Long id) {
        log.info("Deleting notification with ID: {}", id);
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", "id", id));
        notificationRepository.delete(notification);
        log.info("Notification ID: {} deleted", id);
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
