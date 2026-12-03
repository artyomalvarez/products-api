package co.riwi.productos_api.infrastructure.adapter.out.storage;

import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public class AzureBlobImageStorageAdapter implements ImageStoragePort {

    private static final String DEFAULT_CONTENT_TYPE = "application/octet-stream";

    private final BlobContainerClient blobContainerClient;

    public AzureBlobImageStorageAdapter(BlobContainerClient blobContainerClient) {
        this.blobContainerClient = Objects.requireNonNull(
                blobContainerClient,
                "blobContainerClient is required"
        );
    }

    @Override
    public String upload(UUID productId, ProductImage image) {
        Objects.requireNonNull(productId, "productId is required");
        Objects.requireNonNull(image, "image is required");

        String blobKey = "products/" + productId + "/" + UUID.randomUUID() + "." + image.extension();
        BlobClient blobClient = blobContainerClient.getBlobClient(blobKey);

        BlobHttpHeaders headers = new BlobHttpHeaders().setContentType(image.contentType());
        BlobParallelUploadOptions options = new BlobParallelUploadOptions(BinaryData.fromBytes(image.content()))
                .setHeaders(headers);

        blobClient.uploadWithResponse(options, null, null);
        return blobKey;
    }

    @Override
    public Optional<StoredImage> download(String imageKey) {
        if (imageKey == null || imageKey.isBlank()) {
            return Optional.empty();
        }

        BlobClient blobClient = blobContainerClient.getBlobClient(imageKey);
        if (!Boolean.TRUE.equals(blobClient.exists())) {
            return Optional.empty();
        }

        byte[] content = blobClient.downloadContent().toBytes();
        String contentType = Optional.ofNullable(blobClient.getProperties().getContentType())
                .filter(value -> !value.isBlank())
                .orElse(DEFAULT_CONTENT_TYPE);

        return Optional.of(new StoredImage(content, contentType));
    }

    @Override
    public void delete(String imageKey) {
        if (imageKey == null || imageKey.isBlank()) {
            return;
        }
        blobContainerClient.getBlobClient(imageKey).deleteIfExists();
    }
}
