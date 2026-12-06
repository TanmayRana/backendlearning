package com.example.backendLearning.modules.product.dto;

import com.example.backendLearning.modules.product.entity.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class ProductRequest {

    @NotBlank(message = "SKU is mandatory")
    @Size(min = 3, max = 64, message = "SKU must be between 3 and 64 characters")
    private String sku;

    @NotBlank(message = "Product name is mandatory")
    @Size(min = 2, max = 150, message = "Product name must be between 2 and 150 characters")
    private String name;

    private String description;

    @NotBlank(message = "Category is mandatory")
    @Size(max = 100, message = "Category name cannot exceed 100 characters")
    private String category;

    @NotNull(message = "Price is mandatory")
    @DecimalMin(value = "0.01", message = "Price must be strictly positive")
    private BigDecimal price;

    @NotNull(message = "Stock quantity is mandatory")
    @Min(value = 0, message = "Stock quantity cannot be negative")
    private Integer stockQuantity;

    @NotNull(message = "Status is mandatory")
    private ProductStatus status;
}
