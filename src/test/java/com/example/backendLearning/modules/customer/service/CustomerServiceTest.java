package com.example.backendLearning.modules.customer.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.dto.CustomerPatchRequest;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.entity.Customer;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import com.example.backendLearning.modules.customer.mapper.CustomerMapper;
import com.example.backendLearning.modules.customer.repository.CustomerRepository;
import com.example.backendLearning.modules.customer.service.impl.CustomerServiceImpl;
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
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.SliceImpl;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Spy
    private CustomerMapper customerMapper;

    @InjectMocks
    private CustomerServiceImpl customerService;

    private Customer sampleCustomer;
    private CustomerRequest customerRequest;

    @BeforeEach
    void setUp() {
        sampleCustomer = Customer.builder()
                .id(1L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phone("+1234567890")
                .status(CustomerStatus.ACTIVE)
                .build();

        customerRequest = CustomerRequest.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .phone("+1234567890")
                .status(CustomerStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Should successfully create a customer when email does not exist")
    void shouldCreateCustomer() {
        when(customerRepository.existsByEmail("john.doe@example.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenReturn(sampleCustomer);

        CustomerResponse response = customerService.createCustomer(customerRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("john.doe@example.com");
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when email already exists")
    void shouldThrowWhenCreatingDuplicateEmail() {
        when(customerRepository.existsByEmail("john.doe@example.com")).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer(customerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    @DisplayName("Should retrieve customer by ID successfully")
    void shouldGetCustomerById() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));

        CustomerResponse response = customerService.getCustomerById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getFullName()).isEqualTo("John Doe");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when customer ID is absent")
    void shouldThrowWhenCustomerNotFound() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Customer not found");
    }

    @Test
    @DisplayName("Should return paginated customers using offset pagination")
    void shouldReturnOffsetPagedCustomers() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Customer> paged = new PageImpl<>(List.of(sampleCustomer), pageable, 1);
        when(customerRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(paged);

        PageResponse<CustomerResponse> result = customerService.getAllCustomersPaged(
                null, null, null, null, null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getTotalPages()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should return sliced customers without total count")
    void shouldReturnSlicedCustomers() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Customer> pageAsSlice = new PageImpl<>(List.of(sampleCustomer), pageable, 1);
        when(customerRepository.findAll(pageable)).thenReturn(pageAsSlice);

        SliceResponse<CustomerResponse> result = customerService.getAllCustomersSliced(pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.isHasNext()).isFalse();
    }

    @Test
    @DisplayName("Should return cursor-based pagination result")
    void shouldReturnCursorPagedCustomers() {
        Customer second = Customer.builder().id(2L).firstName("Jane").lastName("Smith").email("jane@example.com").status(CustomerStatus.ACTIVE).build();
        when(customerRepository.findNextCustomersByCursor(eq(null), any(Pageable.class)))
                .thenReturn(List.of(sampleCustomer, second));

        CursorResponse<CustomerResponse> result = customerService.getAllCustomersByCursor(null, 1);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.isHasNext()).isTrue();
        assertThat(result.getNextCursor()).isEqualTo("1");
    }

    @Test
    @DisplayName("Should return scroll-based pagination result with encoded cursor")
    void shouldReturnScrollPagedCustomers() {
        Customer second = Customer.builder().id(2L).firstName("Jane").lastName("Smith").email("jane@example.com").status(CustomerStatus.ACTIVE).build();
        when(customerRepository.findCustomersForScroll(eq(null), any(Pageable.class)))
                .thenReturn(List.of(sampleCustomer, second));

        var result = customerService.getCustomersInfiniteScroll(null, 1);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.isHasMore()).isTrue();
        assertThat(result.getNextCursor()).isNotNull();
    }

    @Test
    @DisplayName("Should delete existing customer")
    void shouldDeleteCustomer() {
        when(customerRepository.findById(1L)).thenReturn(Optional.of(sampleCustomer));

        customerService.deleteCustomer(1L);

        verify(customerRepository).delete(sampleCustomer);
    }
}
