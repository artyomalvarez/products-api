package co.riwi.productos_api.application.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidProductException;
import co.riwi.productos_api.domain.exception.ProductImageNotFoundException;
import co.riwi.productos_api.domain.exception.ProductNotFoundException;
import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.ProductStatus;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import co.riwi.productos_api.domain.port.out.ProductRepositoryPort;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01
    };

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    @Mock
    private ImageStoragePort imageStoragePort;

    @InjectMocks
    private ProductService productService;

    @Test
    void createProductShouldPersistValidProduct() {
        UUID generatedId = UUID.randomUUID();
        when(productRepositoryPort.save(any(Product.class))).thenAnswer(invocation -> {
            Product toSave = invocation.getArgument(0);
            return new Product(
                    generatedId,
                    toSave.getName(),
                    toSave.getDescription(),
                    toSave.getPrice(),
                    toSave.getStock(),
                    toSave.getImageKey(),
                    toSave.getStatus(),
                    Instant.now(),
                    Instant.now()
            );
        });

        Product result = productService.createProduct("Laptop", "16GB RAM", new BigDecimal("1200.00"), 5);

        assertEquals(generatedId, result.getId());
        assertEquals("Laptop", result.getName());
        assertEquals(ProductStatus.ACTIVE, result.getStatus());
        verify(productRepositoryPort).save(any(Product.class));
        verifyNoInteractions(imageStoragePort);
    }

    @Test
    void createProductShouldFailWithoutCallingRepositoryWhenInvalid() {
        assertThrows(
                InvalidProductException.class,
                () -> productService.createProduct("", "Desc", new BigDecimal("10.00"), 1)
        );

        verifyNoInteractions(productRepositoryPort, imageStoragePort);
    }

    @Test
    void getProductByIdShouldReturnProductWhenFound() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        Product result = productService.getProductById(id);

        assertEquals(id, result.getId());
    }

    @Test
    void getProductByIdShouldThrowWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(productRepositoryPort.findById(id)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.getProductById(id));
    }

    @Test
    void listProductsShouldReturnAllProducts() {
        List<Product> products = List.of(
                existingProduct(UUID.randomUUID(), null),
                existingProduct(UUID.randomUUID(), "products/1/a.png")
        );
        when(productRepositoryPort.findAll()).thenReturn(products);

        List<Product> result = productService.listProducts();

        assertEquals(2, result.size());
        verify(productRepositoryPort).findAll();
    }

    @Test
    void updateProductShouldValidateAndPersistChanges() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(productRepositoryPort.save(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));

        Product updated = productService.updateProduct(
                id,
                "Laptop Pro",
                "32GB RAM",
                new BigDecimal("1800.00"),
                12,
                ProductStatus.INACTIVE
        );

        assertEquals("Laptop Pro", updated.getName());
        assertEquals(new BigDecimal("1800.00"), updated.getPrice());
        assertEquals(12, updated.getStock());
        assertEquals(ProductStatus.INACTIVE, updated.getStatus());
        verify(productRepositoryPort).save(existing);
    }

    @Test
    void updateProductShouldNotSaveWhenNewDetailsAreInvalid() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        assertThrows(
                InvalidProductException.class,
                () -> productService.updateProduct(id, "Valid", "Desc", BigDecimal.ZERO, 1, ProductStatus.ACTIVE)
        );

        verify(productRepositoryPort, never()).save(any());
    }

    @Test
    void deleteProductShouldDeleteAssociatedImageWhenProductHasImage() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/photo.png";
        Product existing = existingProduct(id, imageKey);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        productService.deleteProduct(id);

        verify(productRepositoryPort).deleteById(id);
        verify(imageStoragePort).delete(imageKey);
    }

    @Test
    void deleteProductShouldNotCallStorageDeleteWhenProductHasNoImage() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        productService.deleteProduct(id);

        verify(productRepositoryPort).deleteById(id);
        verifyNoInteractions(imageStoragePort);
    }

    @Test
    void deleteProductShouldThrowWhenProductDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(productRepositoryPort.findById(id)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class, () -> productService.deleteProduct(id));

        verify(productRepositoryPort, never()).deleteById(any());
        verifyNoInteractions(imageStoragePort);
    }

    @Test
    void uploadProductImageShouldUploadAndAttachImageKey() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        ProductImage image = new ProductImage(VALID_PNG, "image/png");
        String blobKey = "products/" + id + "/new.png";

        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(imageStoragePort.upload(id, image)).thenReturn(blobKey);
        when(productRepositoryPort.save(existing)).thenReturn(existing);

        Product updated = productService.uploadProductImage(id, image);

        assertEquals(blobKey, updated.getImageKey());
        verify(imageStoragePort).upload(id, image);
        verify(productRepositoryPort).save(existing);
        verify(imageStoragePort, never()).delete(any());
    }

    @Test
    void uploadProductImageShouldCompensateBlobWhenRepositorySaveFails() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        ProductImage image = new ProductImage(VALID_PNG, "image/png");
        String blobKey = "products/" + id + "/orphan.png";

        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(imageStoragePort.upload(id, image)).thenReturn(blobKey);
        when(productRepositoryPort.save(existing)).thenThrow(new RuntimeException("DB error"));

        assertThrows(RuntimeException.class, () -> productService.uploadProductImage(id, image));

        verify(imageStoragePort).delete(blobKey);
    }

    @Test
    void uploadProductImageShouldRejectNullImage() {
        UUID id = UUID.randomUUID();

        assertThrows(InvalidImageException.class, () -> productService.uploadProductImage(id, null));

        verifyNoInteractions(productRepositoryPort, imageStoragePort);
    }

    @Test
    void replaceProductImageShouldUploadNewAndDeletePreviousImage() {
        UUID id = UUID.randomUUID();
        String oldKey = "products/" + id + "/old.png";
        String newKey = "products/" + id + "/new.png";
        Product existing = existingProduct(id, oldKey);
        ProductImage newImage = new ProductImage(VALID_PNG, "image/png");

        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(imageStoragePort.upload(id, newImage)).thenReturn(newKey);
        when(productRepositoryPort.save(existing)).thenReturn(existing);

        Product updated = productService.replaceProductImage(id, newImage);

        assertEquals(newKey, updated.getImageKey());
        verify(imageStoragePort).upload(id, newImage);
        verify(productRepositoryPort).save(existing);
        verify(imageStoragePort).delete(oldKey);
    }

    @Test
    void getProductImageShouldReturnStoredImageWhenPresent() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/photo.png";
        Product existing = existingProduct(id, imageKey);
        StoredImage stored = new StoredImage(VALID_PNG, "image/png");

        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(imageStoragePort.download(imageKey)).thenReturn(Optional.of(stored));

        StoredImage result = productService.getProductImage(id);

        assertArrayEquals(VALID_PNG, result.content());
        assertEquals("image/png", result.contentType());
    }

    @Test
    void getProductImageShouldThrowWhenProductHasNoImage() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        assertThrows(ProductImageNotFoundException.class, () -> productService.getProductImage(id));

        verifyNoInteractions(imageStoragePort);
    }

    @Test
    void getProductImageShouldThrowWhenBlobIsMissingInStorage() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/missing.png";
        Product existing = existingProduct(id, imageKey);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(imageStoragePort.download(imageKey)).thenReturn(Optional.empty());

        assertThrows(ProductImageNotFoundException.class, () -> productService.getProductImage(id));
    }

    @Test
    void deleteProductImageShouldClearKeySaveAndDeleteBlob() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/photo.png";
        Product existing = existingProduct(id, imageKey);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(productRepositoryPort.save(existing)).thenReturn(existing);

        productService.deleteProductImage(id);

        assertNull(existing.getImageKey());
        verify(productRepositoryPort).save(existing);
        verify(imageStoragePort).delete(imageKey);
    }

    @Test
    void deleteProductImageShouldThrowWhenProductHasNoImage() {
        UUID id = UUID.randomUUID();
        Product existing = existingProduct(id, null);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));

        assertThrows(ProductImageNotFoundException.class, () -> productService.deleteProductImage(id));

        verify(productRepositoryPort, never()).save(any());
        verifyNoInteractions(imageStoragePort);
    }

    @Test
    void deleteProductShouldNotFailWhenStorageDeleteThrows() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/photo.png";
        Product existing = existingProduct(id, imageKey);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        org.mockito.Mockito.doThrow(new RuntimeException("Storage timeout"))
                .when(imageStoragePort).delete(imageKey);

        productService.deleteProduct(id);

        verify(productRepositoryPort).deleteById(id);
        verify(imageStoragePort).delete(imageKey);
    }

    @Test
    void deleteProductImageShouldNotFailWhenStorageDeleteThrows() {
        UUID id = UUID.randomUUID();
        String imageKey = "products/" + id + "/photo.png";
        Product existing = existingProduct(id, imageKey);
        when(productRepositoryPort.findById(id)).thenReturn(Optional.of(existing));
        when(productRepositoryPort.save(existing)).thenReturn(existing);
        org.mockito.Mockito.doThrow(new RuntimeException("Storage timeout"))
                .when(imageStoragePort).delete(imageKey);

        productService.deleteProductImage(id);

        assertNull(existing.getImageKey());
        verify(productRepositoryPort).save(existing);
        verify(imageStoragePort).delete(imageKey);
    }

    private Product existingProduct(UUID id, String imageKey) {
        return new Product(
                id,
                "Monitor",
                "27 inch",
                new BigDecimal("350.00"),
                4,
                imageKey,
                ProductStatus.ACTIVE,
                Instant.now(),
                Instant.now()
        );
    }
}
