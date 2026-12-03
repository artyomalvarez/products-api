package co.riwi.productos_api.infrastructure.adapter.in.rest;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import co.riwi.productos_api.domain.exception.ProductImageNotFoundException;
import co.riwi.productos_api.domain.exception.ProductNotFoundException;
import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductImage;
import co.riwi.productos_api.domain.model.ProductStatus;
import co.riwi.productos_api.domain.model.StoredImage;
import co.riwi.productos_api.domain.port.in.ProductImageUseCase;
import co.riwi.productos_api.domain.port.in.ProductUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ProductController.class)
@Import(GlobalExceptionHandler.class)
class ProductControllerTest {

    private static final byte[] VALID_PNG = new byte[]{
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x01
    };

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductUseCase productUseCase;

    @MockitoBean
    private ProductImageUseCase productImageUseCase;

    @Test
    void createShouldReturn201WithLocationHeader() throws Exception {
        UUID id = UUID.randomUUID();
        Product created = sampleProduct(id, null);
        when(productUseCase.createProduct("Laptop", "16GB", new BigDecimal("1200.00"), 5))
                .thenReturn(created);

        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Laptop",
                                  "description": "16GB",
                                  "price": 1200.00,
                                  "stock": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/productos/" + id))
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.hasImage").value(false))
                .andExpect(jsonPath("$.imageUrl").doesNotExist());
    }

    @Test
    void createShouldReturn400WhenValidationFails() throws Exception {
        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "price": 0,
                                  "stock": -2
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.price").exists())
                .andExpect(jsonPath("$.fieldErrors.stock").exists());
    }

    @Test
    void listShouldReturn200WithProducts() throws Exception {
        UUID id = UUID.randomUUID();
        when(productUseCase.listProducts()).thenReturn(List.of(sampleProduct(id, "products/" + id + "/a.png")));

        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].hasImage").value(true))
                .andExpect(jsonPath("$[0].imageUrl").value("/api/v1/productos/" + id + "/imagen"));
    }

    @Test
    void getByIdShouldReturn404WhenNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(productUseCase.getProductById(id)).thenThrow(new ProductNotFoundException(id));

        mockMvc.perform(get("/api/v1/productos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getByIdShouldReturn400WhenUuidIsMalformed() throws Exception {
        mockMvc.perform(get("/api/v1/productos/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void updateShouldReturn200WithUpdatedProduct() throws Exception {
        UUID id = UUID.randomUUID();
        Product updated = new Product(
                id, "Laptop Pro", "32GB", new BigDecimal("1800.00"), 8,
                null, ProductStatus.INACTIVE, Instant.now(), Instant.now()
        );
        when(productUseCase.updateProduct(
                id, "Laptop Pro", "32GB", new BigDecimal("1800.00"), 8, ProductStatus.INACTIVE
        )).thenReturn(updated);

        mockMvc.perform(put("/api/v1/productos/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Laptop Pro",
                                  "description": "32GB",
                                  "price": 1800.00,
                                  "stock": 8,
                                  "status": "INACTIVE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop Pro"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
    }

    @Test
    void deleteShouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(productUseCase).deleteProduct(id);

        mockMvc.perform(delete("/api/v1/productos/{id}", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void uploadImageShouldReturn200ForValidPng() throws Exception {
        UUID id = UUID.randomUUID();
        Product withImage = sampleProduct(id, "products/" + id + "/photo.png");
        when(productImageUseCase.uploadProductImage(eq(id), any(ProductImage.class))).thenReturn(withImage);

        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", VALID_PNG);

        mockMvc.perform(multipart("/api/v1/productos/{id}/imagen", id).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasImage").value(true))
                .andExpect(jsonPath("$.imageUrl").value("/api/v1/productos/" + id + "/imagen"));
    }

    @Test
    void uploadImageShouldReturn415ForSpoofedFile() throws Exception {
        UUID id = UUID.randomUUID();
        MockMultipartFile spoofed = new MockMultipartFile("file", "evil.png", "image/png", "not-a-png".getBytes());

        mockMvc.perform(multipart("/api/v1/productos/{id}/imagen", id).file(spoofed))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));
    }

    @Test
    void uploadImageShouldReturn413WhenImageExceedsFiveMegabytes() throws Exception {
        UUID id = UUID.randomUUID();
        byte[] oversized = new byte[(int) ProductImage.MAX_SIZE_BYTES + 1];
        System.arraycopy(VALID_PNG, 0, oversized, 0, VALID_PNG.length);
        MockMultipartFile largeFile = new MockMultipartFile("file", "big.png", "image/png", oversized);

        mockMvc.perform(multipart("/api/v1/productos/{id}/imagen", id).file(largeFile))
                .andExpect(status().is(413))
                .andExpect(jsonPath("$.status").value(413));
    }

    @Test
    void replaceImageShouldReturn200ForPutMultipart() throws Exception {
        UUID id = UUID.randomUUID();
        Product updated = sampleProduct(id, "products/" + id + "/new.png");
        when(productImageUseCase.replaceProductImage(eq(id), any(ProductImage.class))).thenReturn(updated);

        MockMultipartFile file = new MockMultipartFile("file", "new.png", "image/png", VALID_PNG);

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/v1/productos/{id}/imagen", id).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasImage").value(true));
    }

    @Test
    void getImageShouldReturnBytesWithSecurityHeaders() throws Exception {
        UUID id = UUID.randomUUID();
        when(productImageUseCase.getProductImage(id)).thenReturn(new StoredImage(VALID_PNG, "image/png"));

        mockMvc.perform(get("/api/v1/productos/{id}/imagen", id))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(VALID_PNG));
    }

    @Test
    void getImageShouldReturn404WhenProductHasNoImage() throws Exception {
        UUID id = UUID.randomUUID();
        when(productImageUseCase.getProductImage(id)).thenThrow(new ProductImageNotFoundException(id));

        mockMvc.perform(get("/api/v1/productos/{id}/imagen", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteImageShouldReturn204() throws Exception {
        UUID id = UUID.randomUUID();
        doNothing().when(productImageUseCase).deleteProductImage(id);

        mockMvc.perform(delete("/api/v1/productos/{id}/imagen", id))
                .andExpect(status().isNoContent());
    }

    @Test
    void unexpectedExceptionShouldReturnSafe500WithoutLeakingDetails() throws Exception {
        UUID id = UUID.randomUUID();
        doThrow(new RuntimeException("Sensitive SQL detail")).when(productUseCase).getProductById(id);

        mockMvc.perform(get("/api/v1/productos/{id}", id))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.message").value("An unexpected internal error occurred."));
    }

    private Product sampleProduct(UUID id, String imageKey) {
        return new Product(
                id,
                "Laptop",
                "16GB",
                new BigDecimal("1200.00"),
                5,
                imageKey,
                ProductStatus.ACTIVE,
                Instant.now(),
                Instant.now()
        );
    }
}
