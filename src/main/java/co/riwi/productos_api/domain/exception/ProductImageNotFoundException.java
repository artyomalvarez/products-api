package co.riwi.productos_api.domain.exception;

import java.util.UUID;

public class ProductImageNotFoundException extends RuntimeException {

    public ProductImageNotFoundException(UUID productId) {
        super("Product image not found for product id: " + productId);
    }
}
