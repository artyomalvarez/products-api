package co.riwi.productos_api.domain.port.in;

import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import java.util.UUID;

public interface ProductImageUseCase {

    Product uploadProductImage(UUID productId, ProductImage image);

    StoredImage getProductImage(UUID productId);

    Product replaceProductImage(UUID productId, ProductImage image);

    void deleteProductImage(UUID productId);
}
