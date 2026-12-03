package co.riwi.productos_api.infrastructure.adapter.in.rest;

import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String description,
        BigDecimal price,
        int stock,
        boolean hasImage,
        String imageUrl,
        ProductStatus status,
        Instant createdAt,
        Instant updatedAt
) {

    public static ProductResponse from(Product product) {
        String imageUrl = product.hasImage() && product.getId() != null
                ? "/api/v1/productos/" + product.getId() + "/imagen"
                : null;

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.hasImage(),
                imageUrl,
                product.getStatus(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }
}
