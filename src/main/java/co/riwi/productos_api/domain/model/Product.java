package co.riwi.productos_api.domain.model;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidImageException.Reason;
import co.riwi.productos_api.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Product {

    private final UUID id;
    private String name;
    private String description;
    private BigDecimal price;
    private int stock;
    private String imageKey;
    private ProductStatus status;
    private final Instant createdAt;
    private final Instant updatedAt;

    public Product(
            UUID id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            String imageKey,
            ProductStatus status,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.name = validateName(name);
        this.description = normalizeDescription(description);
        this.price = validatePrice(price);
        this.stock = validateStock(stock);
        this.imageKey = normalizeImageKey(imageKey);
        this.status = validateStatus(status);
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static Product create(String name, String description, BigDecimal price, Integer stock) {
        return new Product(
                null,
                name,
                description,
                price,
                stock,
                null,
                ProductStatus.ACTIVE,
                null,
                null
        );
    }

    public void updateDetails(
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            ProductStatus status
    ) {
        String validatedName = validateName(name);
        String normalizedDescription = normalizeDescription(description);
        BigDecimal validatedPrice = validatePrice(price);
        int validatedStock = validateStock(stock);
        ProductStatus validatedStatus = validateStatus(status);

        this.name = validatedName;
        this.description = normalizedDescription;
        this.price = validatedPrice;
        this.stock = validatedStock;
        this.status = validatedStatus;
    }

    public void attachImage(String imageKey) {
        if (imageKey == null || imageKey.isBlank()) {
            throw new InvalidImageException(Reason.INVALID_CONTENT, "Image key cannot be blank.");
        }
        this.imageKey = imageKey.trim();
    }

    public void removeImage() {
        this.imageKey = null;
    }

    public boolean hasImage() {
        return imageKey != null && !imageKey.isBlank();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    public String getImageKey() {
        return imageKey;
    }

    public ProductStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidProductException("Product name is required.");
        }
        return name.trim();
    }

    private static String normalizeDescription(String description) {
        if (description == null) {
            return null;
        }
        String trimmed = description.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static BigDecimal validatePrice(BigDecimal price) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductException("Product price must be greater than zero.");
        }
        return price;
    }

    private static int validateStock(Integer stock) {
        if (stock == null || stock < 0) {
            throw new InvalidProductException("Product stock must be zero or greater.");
        }
        return stock;
    }

    private static ProductStatus validateStatus(ProductStatus status) {
        if (status == null) {
            throw new InvalidProductException("Product status is required.");
        }
        return status;
    }

    private static String normalizeImageKey(String imageKey) {
        if (imageKey == null || imageKey.isBlank()) {
            return null;
        }
        return imageKey.trim();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Product other)) {
            return false;
        }
        if (this.id != null && other.id != null) {
            return Objects.equals(this.id, other.id);
        }
        return stock == other.stock
                && Objects.equals(id, other.id)
                && Objects.equals(name, other.name)
                && Objects.equals(description, other.description)
                && Objects.equals(price, other.price)
                && Objects.equals(imageKey, other.imageKey)
                && status == other.status;
    }

    @Override
    public int hashCode() {
        return id != null ? Objects.hash(id) : Objects.hash(name, description, price, stock, imageKey, status);
    }
}
