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
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Gestión de productos e imágenes")
public class ProductController {

    private final ProductUseCase productUseCase;
    private final ProductImageUseCase productImageUseCase;

    public ProductController(ProductUseCase productUseCase, ProductImageUseCase productImageUseCase) {
        this.productUseCase = productUseCase;
        this.productImageUseCase = productImageUseCase;
    }

    @PostMapping
    @Operation(summary = "Crear un producto")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Producto creado"),
            @ApiResponse(responseCode = "400", description = "Error de validación")
    })
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody CreateProductRequest request) {
        Product created = productUseCase.createProduct(
                request.name(),
                request.description(),
                request.price(),
                request.stock()
        );
        URI location = URI.create("/api/v1/productos/" + created.getId());
        return ResponseEntity.created(location).body(ProductResponse.from(created));
    }

    @GetMapping
    @Operation(summary = "Listar productos")
    @ApiResponse(responseCode = "200", description = "Lista de productos obtenida")
    public ResponseEntity<List<ProductResponse>> list() {
        List<ProductResponse> responses = productUseCase.listProducts().stream()
                .map(ProductResponse::from)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener producto por ID")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto encontrado"),
            @ApiResponse(responseCode = "400", description = "Formato de ID inválido"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(ProductResponse.from(productUseCase.getProductById(id)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar producto")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto actualizado"),
            @ApiResponse(responseCode = "400", description = "Error de validación"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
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
    @Operation(summary = "Eliminar producto y su imagen asociada")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Producto eliminado"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado")
    })
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productUseCase.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir imagen (JPG, PNG o WebP, máx. 5 MB)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagen subida"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida o archivo vacío"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "413", description = "La imagen supera el límite de 5 MB"),
            @ApiResponse(responseCode = "415", description = "Formato de imagen no permitido")
    })
    public ResponseEntity<ProductResponse> uploadImage(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        Product updated = productImageUseCase.uploadProductImage(id, toProductImage(file));
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @GetMapping("/{id}/imagen")
    @Operation(summary = "Consultar imagen del producto")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagen obtenida"),
            @ApiResponse(responseCode = "404", description = "Producto o imagen no encontrados")
    })
    public ResponseEntity<byte[]> getImage(@PathVariable UUID id) {
        StoredImage storedImage = productImageUseCase.getProductImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(storedImage.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate().noTransform())
                .header("X-Content-Type-Options", "nosniff")
                .body(storedImage.content());
    }

    @PutMapping(value = "/{id}/imagen", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Reemplazar imagen del producto (JPG, PNG o WebP, máx. 5 MB)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagen reemplazada"),
            @ApiResponse(responseCode = "400", description = "Solicitud inválida o archivo vacío"),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado"),
            @ApiResponse(responseCode = "413", description = "La imagen supera el límite de 5 MB"),
            @ApiResponse(responseCode = "415", description = "Formato de imagen no permitido")
    })
    public ResponseEntity<ProductResponse> replaceImage(
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file
    ) {
        Product updated = productImageUseCase.replaceProductImage(id, toProductImage(file));
        return ResponseEntity.ok(ProductResponse.from(updated));
    }

    @DeleteMapping("/{id}/imagen")
    @Operation(summary = "Eliminar imagen del producto")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Imagen eliminada"),
            @ApiResponse(responseCode = "404", description = "Producto o imagen no encontrados")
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
