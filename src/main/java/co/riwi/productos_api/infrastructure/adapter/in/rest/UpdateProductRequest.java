package co.riwi.productos_api.infrastructure.adapter.in.rest;

import co.riwi.productos_api.domain.model.ProductStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record UpdateProductRequest(
        @NotBlank(message = "Product name is required.")
        @Size(max = 150, message = "Product name must not exceed 150 characters.")
        String name,

        @Size(max = 1000, message = "Product description must not exceed 1000 characters.")
        String description,

        @NotNull(message = "Product price is required.")
        @DecimalMin(value = "0.01", message = "Product price must be greater than zero.")
        @Digits(integer = 10, fraction = 2, message = "Product price must have at most 10 integer digits and 2 decimals.")
        BigDecimal price,

        @NotNull(message = "Product stock is required.")
        @Min(value = 0, message = "Product stock must be zero or greater.")
        Integer stock,

        @NotNull(message = "Product status is required.")
        ProductStatus status
) {
}
