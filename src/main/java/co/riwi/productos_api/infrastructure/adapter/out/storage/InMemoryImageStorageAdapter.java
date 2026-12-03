package co.riwi.productos_api.infrastructure.adapter.out.storage;

import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryImageStorageAdapter implements ImageStoragePort {

    private final Map<String, StoredImage> store = new ConcurrentHashMap<>();

    @Override
    public String upload(UUID productId, ProductImage image) {
        String key = "products/" + productId + "/" + UUID.randomUUID() + "." + image.extension();
        store.put(key, new StoredImage(image.content(), image.contentType()));
        return key;
    }

    @Override
    public Optional<StoredImage> download(String imageKey) {
        return Optional.ofNullable(store.get(imageKey));
    }

    @Override
    public void delete(String imageKey) {
        if (imageKey != null) {
            store.remove(imageKey);
        }
    }
}
