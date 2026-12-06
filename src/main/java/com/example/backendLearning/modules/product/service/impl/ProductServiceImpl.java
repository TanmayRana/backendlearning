package com.example.backendLearning.modules.product.service.impl;

import com.example.backendLearning.common.api.CursorResponse;
import com.example.backendLearning.common.api.PageResponse;
import com.example.backendLearning.common.api.SliceResponse;
import com.example.backendLearning.common.exception.DuplicateResourceException;
import com.example.backendLearning.common.exception.InvalidPaginationException;
import com.example.backendLearning.common.exception.ResourceNotFoundException;
import com.example.backendLearning.modules.product.dto.ProductPatchRequest;
import com.example.backendLearning.modules.product.dto.ProductRequest;
import com.example.backendLearning.modules.product.dto.ProductResponse;
import com.example.backendLearning.modules.product.entity.Product;
import com.example.backendLearning.modules.product.entity.ProductStatus;
import com.example.backendLearning.modules.product.mapper.ProductMapper;
import com.example.backendLearning.modules.product.repository.ProductRepository;
import com.example.backendLearning.modules.product.service.ProductService;
import com.example.backendLearning.modules.product.specification.ProductSpecification;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "sku", "name", "category", "price", "stockQuantity", "status", "createdAt"
    );

    @Override
    @Transactional
    @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    public ProductResponse createProduct(ProductRequest request) {
        log.info("Creating product with SKU: {}", request.getSku());
        if (productRepository.existsBySku(request.getSku().trim().toUpperCase())) {
            throw new DuplicateResourceException("Product", "SKU", request.getSku());
        }

        Product product = productMapper.toEntity(request);
        Product saved = productRepository.save(product);
        log.info("Product created with ID: {}", saved.getId());
        return productMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PRODUCT_CACHE, key = "#id")
    public ProductResponse getProductById(Long id) {
        log.debug("Fetching product by ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        return productMapper.toResponse(product);
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PRODUCT_LIST_CACHE,
            key = "'paged:' + (#search ?: '') + ':' + (#name ?: '') + ':' + (#category ?: '') + ':' + (#status ?: '') + ':' + (#minPrice ?: '') + ':' + (#maxPrice ?: '') + ':' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public PageResponse<ProductResponse> getAllProductsPaged(
            String search,
            String name,
            String category,
            ProductStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {

        validateSortProperties(pageable.getSort());
        Specification<Product> spec = ProductSpecification.filter(search, name, category, status, minPrice, maxPrice);
        Page<Product> page = productRepository.findAll(spec, pageable);
        return PageResponse.from(page.map(productMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PRODUCT_LIST_CACHE,
            key = "'sliced:' + #pageable.pageNumber + ':' + #pageable.pageSize + ':' + #pageable.sort")
    public SliceResponse<ProductResponse> getAllProductsSliced(Pageable pageable) {
        validateSortProperties(pageable.getSort());
        Slice<Product> slice = productRepository.findAll(pageable);
        return SliceResponse.from(slice.map(productMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = RedisConfig.PRODUCT_LIST_CACHE,
            key = "'cursor:' + (#cursorId ?: 0) + ':' + #limit")
    public CursorResponse<ProductResponse> getAllProductsByCursor(Long cursorId, int limit) {
        if (limit <= 0 || limit > 100) {
            throw new InvalidPaginationException("Cursor limit must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(0, limit + 1, Sort.by("id").ascending());
        List<Product> products = productRepository.findNextProductsByCursor(cursorId, pageable);

        boolean hasNext = products.size() > limit;
        List<Product> resultList = hasNext ? products.subList(0, limit) : products;

        String nextCursor = null;
        if (!resultList.isEmpty() && hasNext) {
            nextCursor = String.valueOf(resultList.get(resultList.size() - 1).getId());
        }

        List<ProductResponse> responseList = resultList.stream()
                .map(productMapper::toResponse)
                .toList();

        return CursorResponse.of(responseList, nextCursor, hasNext, limit);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.PRODUCT_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    )
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        log.info("Updating product with ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        if (productRepository.existsBySkuAndIdNot(request.getSku().trim().toUpperCase(), id)) {
            throw new DuplicateResourceException("Product", "SKU", request.getSku());
        }

        productMapper.updateEntityFromRequest(request, product);
        Product updated = productRepository.save(product);
        log.info("Product with ID: {} updated successfully", id);
        return productMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(
            put = @CachePut(value = RedisConfig.PRODUCT_CACHE, key = "#id"),
            evict = @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    )
    public ProductResponse patchProduct(Long id, ProductPatchRequest request) {
        log.info("Patching product with ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));

        if (request.getSku() != null &&
                productRepository.existsBySkuAndIdNot(request.getSku().trim().toUpperCase(), id)) {
            throw new DuplicateResourceException("Product", "SKU", request.getSku());
        }

        productMapper.patchEntityFromRequest(request, product);
        Product updated = productRepository.save(product);
        log.info("Product with ID: {} patched successfully", id);
        return productMapper.toResponse(updated);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = RedisConfig.PRODUCT_CACHE, key = "#id"),
            @CacheEvict(value = RedisConfig.PRODUCT_LIST_CACHE, allEntries = true)
    })
    public void deleteProduct(Long id) {
        log.info("Deleting product with ID: {}", id);
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", "id", id));
        productRepository.delete(product);
        log.info("Product with ID: {} deleted successfully", id);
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
