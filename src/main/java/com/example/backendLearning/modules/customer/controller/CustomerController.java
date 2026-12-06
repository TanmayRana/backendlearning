package com.example.backendLearning.modules.customer.controller;

import com.example.backendLearning.common.api.ApiResponse;
import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.ScrollResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.customer.dto.CustomerPatchRequest;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.dto.CustomerResponseCallFull;
import java.util.List;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import com.example.backendLearning.modules.customer.service.CustomerService;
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
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customer Management", description = "REST APIs for managing customers with CRUD, filtering, and multiple pagination strategies")
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping("/call")
    @Operation(summary = "Get all customers by calling", description = "Fetches all customers")
    public ResponseEntity<ApiResponse<List<CustomerResponseCallFull>>> getAllCustomersByCalling() {
        List<CustomerResponseCallFull> response = customerService.getAllCustomersByCalling();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping
    @Operation(summary = "Create customer", description = "Registers a new customer")
    public ResponseEntity<ApiResponse<CustomerResponse>> createCustomer(
            @Valid @RequestBody CustomerRequest request) {
        CustomerResponse response = customerService.createCustomer(request);
        return new ResponseEntity<>(ApiResponse.created("Customer created successfully", response), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get customer by ID", description = "Retrieves customer details by primary ID")
    public ResponseEntity<ApiResponse<CustomerResponse>> getCustomerById(@PathVariable Long id) {
        CustomerResponse response = customerService.getCustomerById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping
    @Operation(summary = "Get all customers (Offset Pagination)", description = "Fetches paged customers with universal search keyword and dynamic specification filtering")
    public ResponseEntity<ApiResponse<PageResponse<CustomerResponse>>> getAllCustomersPaged(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant createdTo,
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {

        PageResponse<CustomerResponse> response = customerService.getAllCustomersPaged(
                search, name, email, status, createdFrom, createdTo, pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/sliced")
    @Operation(summary = "Get all customers (Slice Pagination)", description = "Fetches sliced customers without total count overhead")
    public ResponseEntity<ApiResponse<SliceResponse<CustomerResponse>>> getAllCustomersSliced(
            @PageableDefault(page = 0, size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {

        SliceResponse<CustomerResponse> response = customerService.getAllCustomersSliced(pageable);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/cursor")
    @Operation(summary = "Get all customers (Cursor / Keyset Pagination)", description = "Fetches customers based on keyset index cursor (No OFFSET scanning)")
    public ResponseEntity<ApiResponse<CursorResponse<CustomerResponse>>> getAllCustomersByCursor(
            @RequestParam(required = false) Long cursorId,
            @RequestParam(defaultValue = "10") int limit) {

        CursorResponse<CustomerResponse> response = customerService.getAllCustomersByCursor(cursorId, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/scroll")
    @Operation(summary = "Get all customers (Infinite Scroll Pagination)", description = "Infinite scroll endpoint using opaque Base64 cursor tokens, hasMore indicators, and item counts for frontend feeds")
    public ResponseEntity<ApiResponse<ScrollResponse<CustomerResponse>>> getCustomersInfiniteScroll(
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "10") int limit) {

        ScrollResponse<CustomerResponse> response = customerService.getCustomersInfiniteScroll(cursor, limit);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Full update customer", description = "Replaces existing customer fields completely")
    public ResponseEntity<ApiResponse<CustomerResponse>> updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request) {

        CustomerResponse response = customerService.updateCustomer(id, request);
        return ResponseEntity.ok(ApiResponse.success("Customer updated successfully", response));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Partial update customer", description = "Selectively updates provided customer fields")
    public ResponseEntity<ApiResponse<CustomerResponse>> patchCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerPatchRequest request) {

        CustomerResponse response = customerService.patchCustomer(id, request);
        return ResponseEntity.ok(ApiResponse.success("Customer patched successfully", response));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete customer", description = "Removes customer record by ID")
    public ResponseEntity<ApiResponse<Void>> deleteCustomer(@PathVariable Long id) {
        customerService.deleteCustomer(id);
        return ResponseEntity.ok(ApiResponse.noContent("Customer deleted successfully"));
    }
}
