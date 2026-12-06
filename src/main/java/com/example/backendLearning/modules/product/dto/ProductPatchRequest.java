package com.example.backendLearning.modules.product.dto;

import com.example.backendLearning.modules.product.entity.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductPatchRequest {

    @Size(min = 3, max = 64, message = "SKU must be between 3 and 64 characters")
    private String sku;

    @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
    private String name;

    private String description;

    @Size(max = 100, message = "Category name cannot exceed 100 characters")
    private String category;

    @DecimalMin(value = "0.01", message = "Price must be strictly positive")
    private BigDecimal price;

    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    private ProductStatus status;
}
