package com.example.backendLearning.modules.product.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.product.dto.ProductRequest;
import com.example.backendLearning.modules.product.dto.ProductResponse;
import com.example.backendLearning.modules.product.entity.Product;
import com.example.backendLearning.modules.product.entity.ProductStatus;
import com.example.backendLearning.modules.product.mapper.ProductMapper;
import com.example.backendLearning.modules.product.repository.ProductRepository;
import com.example.backendLearning.modules.product.service.impl.ProductServiceImpl;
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
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Spy
    private ProductMapper productMapper;

    @InjectMocks
    private ProductServiceImpl productService;

    private Product sampleProduct;
    private ProductRequest productRequest;

    @BeforeEach
    void setUp() {
        sampleProduct = Product.builder()
                .id(1L)
                .sku("LAPTOP-PRO-15")
                .name("Pro Laptop 15-inch")
                .description("High-performance development laptop")
                .category("Electronics")
                .price(new BigDecimal("1299.99"))
                .stockQuantity(50)
                .status(ProductStatus.AVAILABLE)
                .build();

        productRequest = ProductRequest.builder()
                .sku("LAPTOP-PRO-15")
                .name("Pro Laptop 15-inch")
                .description("High-performance development laptop")
                .category("Electronics")
                .price(new BigDecimal("1299.99"))
                .stockQuantity(50)
                .status(ProductStatus.AVAILABLE)
                .build();
    }

    @Test
    @DisplayName("Should create product when SKU is unique")
    void shouldCreateProduct() {
        when(productRepository.existsBySku("LAPTOP-PRO-15")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenReturn(sampleProduct);

        ProductResponse response = productService.createProduct(productRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getSku()).isEqualTo("LAPTOP-PRO-15");
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Should throw DuplicateResourceException when SKU exists")
    void shouldThrowWhenSkuExists() {
        when(productRepository.existsBySku("LAPTOP-PRO-15")).thenReturn(true);

        assertThatThrownBy(() -> productService.createProduct(productRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Product already exists with SKU");
    }

    @Test
    @DisplayName("Should fetch product by ID")
    void shouldGetProductById() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(sampleProduct));

        ProductResponse response = productService.getProductById(1L);

        assertThat(response).isNotNull();
        assertThat(response.getPrice()).isEqualByComparingTo(new BigDecimal("1299.99"));
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for missing product")
    void shouldThrowWhenProductNotFound() {
        when(productRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getProductById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should return paged products with price filtering")
    void shouldReturnPagedProducts() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Product> paged = new PageImpl<>(List.of(sampleProduct), pageable, 1);
        when(productRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(paged);

        PageResponse<ProductResponse> result = productService.getAllProductsPaged(
                null, "Laptop", "Electronics", ProductStatus.AVAILABLE,
                new BigDecimal("1000"), new BigDecimal("2000"), pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("Should return cursor paged products")
    void shouldReturnCursorPagedProducts() {
        Product second = Product.builder().id(2L).sku("MOUSE-01").name("Wireless Mouse").category("Electronics").price(new BigDecimal("29.99")).stockQuantity(100).status(ProductStatus.AVAILABLE).build();
        when(productRepository.findNextProductsByCursor(eq(null), any(Pageable.class)))
                .thenReturn(List.of(sampleProduct, second));

        CursorResponse<ProductResponse> result = productService.getAllProductsByCursor(null, 1);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.isHasNext()).isTrue();
        assertThat(result.getNextCursor()).isEqualTo("1");
    }
}
