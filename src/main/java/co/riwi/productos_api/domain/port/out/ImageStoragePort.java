package co.riwi.productos_api.domain.port.out;

import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import java.util.Optional;
import java.util.UUID;

public interface ImageStoragePort {

    String upload(UUID productId, ProductImage image);

    Optional<StoredImage> download(String imageKey);

    void delete(String imageKey);
}
