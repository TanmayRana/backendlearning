package com.example.backendLearning.modules.customer.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.ScrollResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.common.util.CursorUtils;
import com.example.backendLearning.modules.customer.dto.CustomerPatchRequest;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.dto.CustomerResponseCallFull;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import com.example.backendLearning.modules.customer.mapper.CustomerMapper;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.customer.service.CustomerService;
import com.example.backendLearning.modules.customer.specification.CustomerSpecification;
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
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;
    private final CustomerMapper customerMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("id", "firstName", "lastName", "email", "createdAt", "status");

    @Override
    @Transactional
    public List<CustomerResponseCallFull> getAllCustomersByCalling(){
        log.info("Getting all customers");
        return customerRepository.findAllCustomerRes();
    }

    @Override
    @Transactional
    @CacheEvict(value = RedisConfig.CUSTOMER_LIST_CACHE, allEntries = true)
    public CustomerResponse createCustomer(CustomerRequest request) {
        log.info("Creating customer with email: {}", request.getEmail());
        if (customerRepository.existsByEmail(request.getEmail().trim().toLowerCase())) {
            throw new DuplicateResourceException("Customer", "email", request.getEmail());
        }

        Customer customer = customerMapper.toEntity(request);
        Customer savedCustomer = customerRepository.save(customer);
        log.info("Customer created with ID: {}", savedCustomer.getId());
        return customerMapper.toResponse(savedCustomer);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.CUSTOMER_CACHE, key = "#id")
    public CustomerResponse getCustomerById(Long id) {
        log.debug("Fetching customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        return customerMapper.toResponse(customer);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.CUSTOMER_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#name ?: '') + ':' + (#email ?: '') + ':' + (#status ?: '') + ':' + (#createdFrom ?: '') + ':' + (#createdTo ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<CustomerResponse> getAllCustomersPaged(
            String search,
            String name,
            String email,
            CustomerStatus status,
            Instant createdFrom,
            Instant createdTo,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());

        Specification<Customer> spec = CustomerSpecification.filter(search, name, email, status, createdFrom, createdTo);
        Page<Customer> customerPage = customerRepository.findAll(spec, pageable);

        Page<CustomerResponse> responsePage = customerPage.map(customerMapper::toResponse);
        return PageResponse.from(responsePage);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.CUSTOMER_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<CustomerResponse> getAllCustomersSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Slice<Customer> customerSlice = customerRepository.findAll(pageable);
        Slice<CustomerResponse> responseSlice = customerSlice.map(customerMapper::toResponse);
        return SliceResponse.from(responseSlice);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.CUSTOMER_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<CustomerResponse> getAllCustomersByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        // Fetch limit + 1 records to check if there is a next page
        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Customer> customers = customerRepository.findNextCustomersByCursor(cursorId, pageable);

        boolean hasNext = customers.size() > limit;
        List<Customer> resultList = hasNext ? customers.subList(0, limit) : customers;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<CustomerResponse> responseList = resultList.stream()
                .map(customerMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.CUSTOMER_LIST_CACHE,
            key = "'scroll:' + (#cursor ?: 'initial') + ':' + #limit")
    public ScrollResponse<CustomerResponse> getCustomersInfiniteScroll(String cursor, int limit) {

        log.info("Getting customers for scroll with cursor: {} and limit: {}", cursor, limit);

        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Scroll limit must be between 1 and 100");
        }

        Long afterId = CursorUtils.decode(cursor);

        // Fetch limit + 1 items to determine hasMore without COUNT(*)
        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Customer> customers = customerRepository.findCustomersForScroll(afterId, pageable);

        boolean hasMore = customers.size() > limit;
        List<Customer> content = hasMore ? customers.subList(0, limit) : customers;

        String nextCursor = null;
        String prevCursor = null;

        if (!content.isEmpty()) {
            if (hasMore) {
                nextCursor = CursorUtils.encode(content.get(content.size() - 1).getId());
            }
            if (afterId != null) {
                prevCursor = CursorUtils.encode(content.get(0).getId());
            }
        }

        List<CustomerResponse> items = content.stream()
                .map(customerMapper::toResponse)
                .toList();

        return ScrollResponse.of(items, nextCursor, prevCursor, hasMore, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.CUSTOMER_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.CUSTOMER_LIST_CACHE, allEntries = true)
    )
    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        log.info("Updating customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));

        if (customerRepository.existsByEmailAndIdNot(request.getEmail().trim().toLowerCase(), id)) {
            throw new DuplicateResourceException("Customer", "email", request.getEmail());
        }

        customerMapper.updateEntityFromRequest(request, customer);
        Customer updatedCustomer = customerRepository.save(customer);
        log.info("Customer with ID: {} updated successfully", id);
        return customerMapper.toResponse(updatedCustomer);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.CUSTOMER_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.CUSTOMER_LIST_CACHE, allEntries = true)
    )
    public CustomerResponse patchCustomer(Long id, CustomerPatchRequest request) {
        log.info("Patching customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));

        if (request.getEmail() != null &&
                customerRepository.existsByEmailAndIdNot(request.getEmail().trim().toLowerCase(), id)) {
            throw new DuplicateResourceException("Customer", "email", request.getEmail());
        }

        customerMapper.patchEntityFromRequest(request, customer);
        Customer updatedCustomer = customerRepository.save(customer);
        log.info("Customer with ID: {} patched successfully", id);
        return customerMapper.toResponse(updatedCustomer);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.CUSTOMER_CACHE, key = "#id"),
            @CacheEvict(value = RedisConfig.CUSTOMER_LIST_CACHE, allEntries = true)
    })
    public void deleteCustomer(Long id) {
        log.info("Deleting customer with ID: {}", id);
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "id", id));
        customerRepository.delete(customer);
        log.info("Customer with ID: {} deleted", id);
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
