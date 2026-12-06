package com.example.backendLearning.modules.customer.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.ScrollResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.customer.dto.CustomerPatchRequest;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.dto.CustomerResponseCallFull;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;

public interface CustomerService {

    List<CustomerResponseCallFull> getAllCustomersByCalling();

    CustomerResponse createCustomer(CustomerRequest request);

    CustomerResponse getCustomerById(Long id);

    // 1. Offset Pagination
    PageResponse<CustomerResponse> getAllCustomersPaged(
            String search,
            String name,
            String email,
            CustomerStatus status,
            Instant createdFrom,
            Instant createdTo,
            Pageable pageable);

    // 2. Slice Pagination (No heavy count query)
    SliceResponse<CustomerResponse> getAllCustomersSliced(Pageable pageable);

    // 3. Cursor / Keyset Pagination (Fast indexed cursor for infinite scroll/feed)
    CursorResponse<CustomerResponse> getAllCustomersByCursor(Long cursorId, int limit);

    // 4. Dedicated Infinite Scroll Pagination (Base64 opaque cursor token, prev/next scroll)
    ScrollResponse<CustomerResponse> getCustomersInfiniteScroll(String cursor, int limit);

    CustomerResponse updateCustomer(Long id, CustomerRequest request);

    CustomerResponse patchCustomer(Long id, CustomerPatchRequest request);

    void deleteCustomer(Long id);
}
