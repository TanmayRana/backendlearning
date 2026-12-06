package com.example.backendLearning.modules.product.service;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.modules.product.dto.ProductPatchRequest;
import com.example.backendLearning.modules.product.dto.ProductRequest;
import com.example.backendLearning.modules.product.dto.ProductResponse;
import com.example.backendLearning.modules.product.entity.ProductStatus;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface ProductService {

    ProductResponse createProduct(ProductRequest request);

    ProductResponse getProductById(Long id);

    PageResponse<ProductResponse> getAllProductsPaged(
            String search,
            String name,
            String category,
            ProductStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable);

    SliceResponse<ProductResponse> getAllProductsSliced(Pageable pageable);

    CursorResponse<ProductResponse> getAllProductsByCursor(Long cursorId, int limit);

    ProductResponse updateProduct(Long id, ProductRequest request);

    ProductResponse patchProduct(Long id, ProductPatchRequest request);

    void deleteProduct(Long id);
}
