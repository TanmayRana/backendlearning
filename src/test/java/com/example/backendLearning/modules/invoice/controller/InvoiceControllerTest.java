package com.example.backendLearning.modules.invoice.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.invoice.dto.InvoiceItemRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceRequest;
import com.example.backendLearning.modules.invoice.dto.InvoiceResponse;
import com.example.backendLearning.modules.invoice.entity.InvoiceStatus;
import com.example.backendLearning.modules.invoice.service.InvoiceService;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InvoiceController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class InvoiceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private InvoiceService invoiceService;

    private InvoiceResponse sampleResponse;
    private InvoiceRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = InvoiceResponse.builder()
                .id(1L)
                .invoiceNumber("INV-ABCD1234")
                .customerId(5L)
                .customerName("Diana Prince")
                .customerEmail("diana@themyscira.gov")
                .subtotal(new BigDecimal("200.00"))
                .tax(new BigDecimal("20.00"))
                .totalAmount(new BigDecimal("220.00"))
                .status(InvoiceStatus.DRAFT)
                .dueDate(LocalDate.now().plusDays(30))
                .build();

        validRequest = InvoiceRequest.builder()
                .customerId(5L)
                .dueDate(LocalDate.now().plusDays(30))
                .taxPercentage(new BigDecimal("10.00"))
                .items(List.of(InvoiceItemRequest.builder().productId(1L).quantity(2).build()))
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/invoices - success")
    void shouldCreateInvoice() throws Exception {
        when(invoiceService.createInvoice(any(InvoiceRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.invoiceNumber").value("INV-ABCD1234"))
                .andExpect(jsonPath("$.data.totalAmount").value(220.00));
    }

    @Test
    @DisplayName("POST /api/v1/invoices - reject empty items list")
    void shouldRejectEmptyItems() throws Exception {
        validRequest.setItems(Collections.emptyList());

        mockMvc.perform(post("/api/v1/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.items").exists());
    }

    @Test
    @DisplayName("GET /api/v1/invoices/{id} - success")
    void shouldGetInvoiceById() throws Exception {
        when(invoiceService.getInvoiceById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/invoices/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/invoices/{id} - not found")
    void shouldReturn404WhenNotFound() throws Exception {
        when(invoiceService.getInvoiceById(99L))
                .thenThrow(new ResourceNotFoundException("Invoice", "id", 99L));

        mockMvc.perform(get("/api/v1/invoices/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /api/v1/invoices - paged")
    void shouldGetPagedInvoices() throws Exception {
        PageResponse<InvoiceResponse> page = PageResponse.<InvoiceResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(invoiceService.getAllInvoicesPaged(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/invoices")
                        .param("customerId", "5")
                        .param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].invoiceNumber").value("INV-ABCD1234"));
    }

    @Test
    @DisplayName("PATCH /api/v1/invoices/{id}/status - success")
    void shouldUpdateInvoiceStatus() throws Exception {
        sampleResponse.setStatus(InvoiceStatus.PAID);
        when(invoiceService.updateStatus(1L, InvoiceStatus.PAID)).thenReturn(sampleResponse);

        mockMvc.perform(patch("/api/v1/invoices/{id}/status", 1L)
                        .param("status", "PAID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("PAID"));
    }

    @Test
    @DisplayName("DELETE /api/v1/invoices/{id} - success")
    void shouldDeleteInvoice() throws Exception {
        doNothing().when(invoiceService).deleteInvoice(1L);

        mockMvc.perform(delete("/api/v1/invoices/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
