package co.riwi.productos_api.infrastructure.adapter.in.rest;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidImageException.Reason;
import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.in.ProductImageUseCase;
import co.riwi.productos_api.domain.port.in.ProductUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Products", description = "CRUD operations for products and product images")
public class ProductController {

    private final ProductUseCase productUseCase;
    private final ProductImageUseCase productImageUseCase;

    public ProductController(ProductUseCase productUseCase, ProductImageUseCase productImageUseCase) {
        this.productUseCase = productUseCase;
        this.productImageUseCase = productImageUseCase;
    }

    @PostMapping
    @Operation(summary = "Create a new product")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Product created"),
            @ApiResponse(responseCode = "400", description = "Validation error")
    })
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        Product created = productUseCase.createProduct(
                request.name(),
                request.description(),
                request.price(),
                request.stock()
        );
        URI location = URI.create("/api/products/" + created.getId());
        return ResponseEntity.created(location).body(ProductResponse.from(created));
    }

    @GetMapping
    @Operation(summary = "List all products")
    @ApiResponse(responseCode = "200", description = "Products retrieved")
    public ResponseEntity<List<ProductResponse>> list() {
        List<ProductResponse> responses = productUseCase.listProducts().stream()
                .map(ProductResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a product by ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product found"),
            @ApiResponse(responseCode = "400", description = "Invalid product ID format"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ProductResponse.from(productUseCase.getProductById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an existing product")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Product updated"),
            @ApiResponse(responseCode = "400", description = "Validation error"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<ProductResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        Product updated = productUseCase.updateProduct(
                id,
                request.name(),
                request.description(),
                request.price(),
                request.stock(),
                request.status()
        );
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a product and its associated image")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Product deleted"),
            @ApiResponse(responseCode = "404", description = "Product not found")
    })
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productUseCase.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an image for a product (JPG, PNG or WebP, max 5 MB)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Image uploaded"),
            @ApiResponse(responseCode = "400", description = "Invalid request or empty file"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "413", description = "Image exceeds 5 MB limit"),
            @ApiResponse(responseCode = "415", description = "Unsupported image format")
    })
    public ResponseEntity<ProductResponse> uploadImage(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        Product updated = productImageUseCase.uploadProductImage(id, toProductImage(file));
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @GetMapping("/{id}/image")
    @Operation(summary = "Download a product image")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Image retrieved"),
            @ApiResponse(responseCode = "404", description = "Product or image not found")
    })
    public ResponseEntity<byte[]> getImage(@PathVariable UUID id) {
        StoredImage storedImage = productImageUseCase.getProductImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedImage.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate().noTransform())
                .header("X-Content-Type-Options", "nosniff")
                .body(storedImage.content());
    }

    @PutMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Replace an existing product image (JPG, PNG or WebP, max 5 MB)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Image replaced"),
            @ApiResponse(responseCode = "400", description = "Invalid request or empty file"),
            @ApiResponse(responseCode = "404", description = "Product not found"),
            @ApiResponse(responseCode = "413", description = "Image exceeds 5 MB limit"),
            @ApiResponse(responseCode = "415", description = "Unsupported image format")
    })
    public ResponseEntity<ProductResponse> replaceImage(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        Product updated = productImageUseCase.replaceProductImage(id, toProductImage(file));
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @DeleteMapping("/{id}/image")
    @Operation(summary = "Delete a product image")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Image deleted"),
            @ApiResponse(responseCode = "404", description = "Product or image not found")
    })
    public ResponseEntity<Void> deleteImage(@PathVariable UUID id) {
        productImageUseCase.deleteProductImage(id);
        return ResponseEntity.noContent().build();
    }

    private ProductImage toProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException(Reason.EMPTY, "Image file cannot be empty.");
        }
        if (file.getSize() > ProductImage.MAX_SIZE_BYTES) {
            throw new InvalidImageException(
                    Reason.SIZE_EXCEEDED,
                    "Image exceeds the maximum allowed size of 5 MB."
            );
        }
        try {
            return new ProductImage(file.getBytes(), file.getContentType());
        } catch (IOException ex) {
            throw new InvalidImageException(Reason.INVALID_CONTENT, "Unable to read uploaded image.");
        }
    }
}
