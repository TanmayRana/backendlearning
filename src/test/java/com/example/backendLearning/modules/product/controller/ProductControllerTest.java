package com.example.backendLearning.modules.product.controller;

import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.exception.GlobalExceptionHandler;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.product.dto.ProductRequest;
import com.example.backendLearning.modules.product.dto.ProductResponse;
import com.example.backendLearning.modules.product.entity.ProductStatus;
import com.example.backendLearning.modules.product.service.ProductService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({GlobalExceptionHandler.class, ApiSecurityConfig.class})
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper objectMapper;

    @MockitoBean
    private ProductService productService;

    private ProductResponse sampleResponse;
    private ProductRequest validRequest;

    @BeforeEach
    void setUp() {
        sampleResponse = ProductResponse.builder()
                .id(1L)
                .sku("KB-MECH-01")
                .name("Mechanical Keyboard")
                .category("Electronics")
                .price(new BigDecimal("89.99"))
                .stockQuantity(25)
                .status(ProductStatus.AVAILABLE)
                .build();

        validRequest = ProductRequest.builder()
                .sku("KB-MECH-01")
                .name("Mechanical Keyboard")
                .category("Electronics")
                .price(new BigDecimal("89.99"))
                .stockQuantity(25)
                .status(ProductStatus.AVAILABLE)
                .build();
    }

    @Test
    @DisplayName("POST /api/v1/products - success")
    void shouldCreateProduct() throws Exception {
        when(productService.createProduct(any(ProductRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sku").value("KB-MECH-01"))
                .andExpect(jsonPath("$.data.price").value(89.99));
    }

    @Test
    @DisplayName("POST /api/v1/products - validation error on negative price")
    void shouldRejectNegativePrice() throws Exception {
        validRequest.setPrice(new BigDecimal("-10.00"));

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.validationErrors.price").exists());
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} - success")
    void shouldGetProductById() throws Exception {
        when(productService.getProductById(1L)).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/v1/products/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1L));
    }

    @Test
    @DisplayName("GET /api/v1/products/{id} - not found")
    void shouldReturn404WhenNotFound() throws Exception {
        when(productService.getProductById(99L))
                .thenThrow(new ResourceNotFoundException("Product", "id", 99L));

        mockMvc.perform(get("/api/v1/products/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("GET /api/v1/products - paged")
    void shouldGetPagedProducts() throws Exception {
        PageResponse<ProductResponse> page = PageResponse.<ProductResponse>builder()
                .content(List.of(sampleResponse))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .build();

        when(productService.getAllProductsPaged(any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/v1/products")
                        .param("category", "Electronics")
                        .param("minPrice", "50")
                        .param("maxPrice", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].sku").value("KB-MECH-01"));
    }

    @Test
    @DisplayName("DELETE /api/v1/products/{id} - success")
    void shouldDeleteProduct() throws Exception {
        doNothing().when(productService).deleteProduct(1L);

        mockMvc.perform(delete("/api/v1/products/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
