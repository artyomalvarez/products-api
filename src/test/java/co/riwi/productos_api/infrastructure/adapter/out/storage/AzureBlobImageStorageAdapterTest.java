package co.riwi.productos_api.infrastructure.adapter.out.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AzureBlobImageStorageAdapterTest {

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01
    };

    @Mock
    private BlobContainerClient blobContainerClient;

    @Mock
    private BlobClient blobClient;

    @InjectMocks
    private AzureBlobImageStorageAdapter adapter;

    @Test
    void uploadShouldGenerateUnpredictableKeyAndUploadWithContentType() {
        UUID productId = UUID.randomUUID();
        ProductImage image = new ProductImage(VALID_PNG, "image/png");
        when(blobContainerClient.getBlobClient(anyString())).thenReturn(blobClient);

        String key = adapter.upload(productId, image);

        assertTrue(key.startsWith("products/" + productId + "/"));
        assertTrue(key.endsWith(".png"));
        verify(blobContainerClient).getBlobClient(key);

        ArgumentCaptor<BlobParallelUploadOptions> optionsCaptor =
                ArgumentCaptor.forClass(BlobParallelUploadOptions.class);
        verify(blobClient).uploadWithResponse(optionsCaptor.capture(), eq(null), eq(null));

        BlobParallelUploadOptions options = optionsCaptor.getValue();
        byte[] uploaded = BinaryData.fromFlux(options.getDataFlux()).block().toBytes();
        assertArrayEquals(VALID_PNG, uploaded);
        assertEquals("image/png", options.getHeaders().getContentType());
    }

    @Test
    void downloadShouldReturnStoredImageWhenBlobExists() {
        String key = "products/123/photo.png";
        BlobProperties properties = mock(BlobProperties.class);
        when(blobContainerClient.getBlobClient(key)).thenReturn(blobClient);
        when(blobClient.exists()).thenReturn(true);
        when(blobClient.downloadContent()).thenReturn(BinaryData.fromBytes(VALID_PNG));
        when(blobClient.getProperties()).thenReturn(properties);
        when(properties.getContentType()).thenReturn("image/png");

        Optional<StoredImage> result = adapter.download(key);

        assertTrue(result.isPresent());
        assertArrayEquals(VALID_PNG, result.get().content());
        assertEquals("image/png", result.get().contentType());
    }

    @Test
    void downloadShouldReturnEmptyWhenBlobDoesNotExist() {
        String key = "products/123/missing.png";
        when(blobContainerClient.getBlobClient(key)).thenReturn(blobClient);
        when(blobClient.exists()).thenReturn(false);

        Optional<StoredImage> result = adapter.download(key);

        assertTrue(result.isEmpty());
    }

    @Test
    void downloadShouldReturnEmptyWhenKeyIsBlank() {
        assertTrue(adapter.download("   ").isEmpty());
        assertTrue(adapter.download(null).isEmpty());
        verifyNoInteractions(blobContainerClient);
    }

    @Test
    void deleteShouldDeleteIfExistsWhenKeyIsValid() {
        String key = "products/123/photo.png";
        when(blobContainerClient.getBlobClient(key)).thenReturn(blobClient);

        adapter.delete(key);

        verify(blobClient).deleteIfExists();
    }

    @Test
    void deleteShouldDoNothingWhenKeyIsNullOrBlank() {
        adapter.delete(null);
        adapter.delete("   ");

        verifyNoInteractions(blobContainerClient);
    }
}
