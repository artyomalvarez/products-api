package co.riwi.productos_api.domain.port.in;

import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ProductUseCase {

    Product createProduct(String name, String description, BigDecimal price, Integer stock);

    Product getProductById(UUID id);

    List<Product> listProducts();

    Product updateProduct(
            UUID id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            ProductStatus status
    );

    void deleteProduct(UUID id);
}
