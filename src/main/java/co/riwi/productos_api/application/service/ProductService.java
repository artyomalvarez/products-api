package co.riwi.productos_api.application.service;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidImageException.Reason;
import co.riwi.productos_api.domain.exception.ProductImageNotFoundException;
import co.riwi.productos_api.domain.exception.ProductNotFoundException;
import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.ProductStatus;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.in.ProductImageUseCase;
import co.riwi.productos_api.domain.port.in.ProductUseCase;
import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import co.riwi.productos_api.domain.port.out.ProductRepositoryPort;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class ProductService implements ProductUseCase, ProductImageUseCase {

    private static final Logger LOGGER = System.getLogger(ProductService.class.getName());

    private final ProductRepositoryPort productRepositoryPort;
    private final ImageStoragePort imageStoragePort;

    public ProductService(
            ProductRepositoryPort productRepositoryPort,
            ImageStoragePort imageStoragePort
    ) {
        this.productRepositoryPort = Objects.requireNonNull(
                productRepositoryPort,
                "productRepositoryPort is required"
        );
        this.imageStoragePort = Objects.requireNonNull(
                imageStoragePort,
                "imageStoragePort is required"
        );
    }

    @Override
    public Product createProduct(String name, String description, BigDecimal price, Integer stock) {
        Product product = Product.create(name, description, price, stock);
        return productRepositoryPort.save(product);
    }

    @Override
    public Product getProductById(UUID id) {
        return findExistingProduct(id);
    }

    @Override
    public List<Product> listProducts() {
        return productRepositoryPort.findAll();
    }

    @Override
    public Product updateProduct(
            UUID id,
            String name,
            String description,
            BigDecimal price,
            Integer stock,
            ProductStatus status
    ) {
        Product product = findExistingProduct(id);
        product.updateDetails(name, description, price, stock, status);
        return productRepositoryPort.save(product);
    }

    @Override
    public void deleteProduct(UUID id) {
        Product product = findExistingProduct(id);
        String imageKey = product.getImageKey();

        productRepositoryPort.deleteById(id);

        if (imageKey != null && !imageKey.isBlank()) {
            deleteImageBestEffort(imageKey);
        }
    }

    @Override
    public Product uploadProductImage(UUID productId, ProductImage image) {
        return storeOrReplaceImage(productId, image);
    }

    @Override
    public StoredImage getProductImage(UUID productId) {
        Product product = findExistingProduct(productId);
        if (!product.hasImage()) {
            throw new ProductImageNotFoundException(productId);
        }
        return imageStoragePort.download(product.getImageKey())
                .orElseThrow(() -> new ProductImageNotFoundException(productId));
    }

    @Override
    public Product replaceProductImage(UUID productId, ProductImage image) {
        return storeOrReplaceImage(productId, image);
    }

    @Override
    public void deleteProductImage(UUID productId) {
        Product product = findExistingProduct(productId);
        if (!product.hasImage()) {
            throw new ProductImageNotFoundException(productId);
        }
        String imageKey = product.getImageKey();
        product.removeImage();
        productRepositoryPort.save(product);
        deleteImageBestEffort(imageKey);
    }

    private Product storeOrReplaceImage(UUID productId, ProductImage image) {
        if (image == null) {
            throw new InvalidImageException(Reason.EMPTY, "Image file cannot be empty.");
        }

        Product product = findExistingProduct(productId);
        String previousImageKey = product.getImageKey();
        String newImageKey = imageStoragePort.upload(productId, image);

        Product saved;
        try {
            product.attachImage(newImageKey);
            saved = productRepositoryPort.save(product);
        } catch (RuntimeException ex) {
            // Compensate newly uploaded blob if persisting the product fails.
            deleteImageBestEffort(newImageKey);
            throw ex;
        }

        if (previousImageKey != null && !previousImageKey.isBlank() && !previousImageKey.equals(newImageKey)) {
            deleteImageBestEffort(previousImageKey);
        }

        return saved;
    }

    private void deleteImageBestEffort(String imageKey) {
        try {
            imageStoragePort.delete(imageKey);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Failed to delete image blob with key: {0}", imageKey);
        }
    }

    private Product findExistingProduct(UUID id) {
        if (id == null) {
            throw new ProductNotFoundException("Product id cannot be null.");
        }
        return productRepositoryPort.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }
}
