package com.example.backendLearning.modules.customer.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.customer.dto.CustomerRequest;
import com.example.backendLearning.modules.customer.dto.CustomerResponse;
import com.example.backendLearning.modules.customer.entity.CustomerStatus;
import com.example.backendLearning.modules.customer.service.CustomerService;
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

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private CustomerService customerService;

    private CustomerResponse sampleResponse;
    private CustomerRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = CustomerResponse.builder()
                .id(1L)
                .firstName("Alice")
                .lastName("Wonder")
                .fullName("Alice Wonder")
                .email("alice@example.com")
                .phone("+1987654321")
                .status(CustomerStatus.ACTIVE)
                .build();

        validRequest = CustomerRequest.builder()
                .firstName("Alice")
                .lastName("Wonder")
                .email("alice@example.com")
                .phone("+1987654321")
                .status(CustomerStatus.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/customers - success")
    void shouldCreateCustomer() throws Exception {
        when(customerService.createCustomer(any(CustomerRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L))
                .andExpect(jsonPath("$.data.email").value("alice@example.com"));
    }

    @Test
    @DisplayName("POST /api/v1/customers - validation failure")
    void shouldFailValidationOnBlankEmail() throws Exception {
        validRequest.setEmail("");

        mockMvc.perform(post("/api/v1/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.email").exists());
    }

    @Test
    @DisplayName("GET /api/v1/customers/{id} - success")
    void shouldGetCustomerById() throws Exception {
        when(customerService.getCustomerById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/customers/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/customers/{id} - not found")
    void shouldReturn404WhenNotFound() throws Exception {
        when(customerService.getCustomerById(99L))
                .thenThrow(new ResourceNotFoundException("Customer", "id", 99L));

        mockMvc.perform(get("/api/v1/customers/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Customer not found with id: '99'"));
    }

    @Test
    @DisplayName("GET /api/v1/customers - offset pagination")
    void shouldGetPagedCustomers() throws Exception {
        PageResponse<CustomerResponse> pageResponse = PageResponse.<CustomerResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(customerService.getAllCustomersPaged(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(pageResponse);

        mockMvc.perform(get("/api/v1/customers")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].email").value("alice@example.com"));
    }

    @Test
    @DisplayName("GET /api/v1/customers/scroll - infinite scroll pagination")
    void shouldGetScrollCustomers() throws Exception {
        var scrollResponse = com.example.backendLearning.common.api.ScrollResponse.<CustomerResponse>of(
                List.of(sampleResponse), "MQ", null, true, 10);

        when(customerService.getCustomersInfiniteScroll(any(), eq(10)))
                .thenReturn(scrollResponse);

        mockMvc.perform(get("/api/v1/customers/scroll")
                        .param("limit", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].email").value("alice@example.com"))
                .andExpect(jsonPath("$.data.hasMore").value(true))
                .andExpect(jsonPath("$.data.nextCursor").value("MQ"));
    }

    @Test
    @DisplayName("DELETE /api/v1/customers/{id} - success")
    void shouldDeleteCustomer() throws Exception {
        doNothing().when(customerService).deleteCustomer(1L);

        mockMvc.perform(delete("/api/v1/customers/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
