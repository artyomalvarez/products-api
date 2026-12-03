package co.riwi.productos_api.domain.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.riwi.productos_api.domain.exception.InvalidImageException;
import co.riwi.productos_api.domain.exception.InvalidProductException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ProductTest {

    @Test
    void createShouldBuildActiveProductWithTrimmedFields() {
        Product product = Product.create(
                "  Laptop Pro  ",
                "  16GB RAM  ",
                new BigDecimal("1999.99"),
                10
        );

        assertNull(product.getId());
        assertEquals("Laptop Pro", product.getName());
        assertEquals("16GB RAM", product.getDescription());
        assertEquals(new BigDecimal("1999.99"), product.getPrice());
        assertEquals(10, product.getStock());
        assertEquals(ProductStatus.ACTIVE, product.getStatus());
        assertFalse(product.hasImage());
        assertNull(product.getImageKey());
    }

    @Test
    void createShouldAllowZeroStockAndNullDescription() {
        Product product = Product.create("Mouse", null, new BigDecimal("25.50"), 0);

        assertEquals(0, product.getStock());
        assertNull(product.getDescription());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void createShouldRejectBlankName(String invalidName) {
        assertThrows(
                InvalidProductException.class,
                () -> Product.create(invalidName, "Desc", new BigDecimal("10.00"), 1)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "0.00", "-1", "-0.01"})
    void createShouldRejectNonPositivePrice(String invalidPrice) {
        assertThrows(
                InvalidProductException.class,
                () -> Product.create("Keyboard", "Desc", new BigDecimal(invalidPrice), 5)
        );
    }

    @Test
    void createShouldRejectNullPrice() {
        assertThrows(
                InvalidProductException.class,
                () -> Product.create("Keyboard", "Desc", null, 5)
        );
    }

    @Test
    void createShouldRejectNegativeOrNullStock() {
        assertThrows(
                InvalidProductException.class,
                () -> Product.create("Keyboard", "Desc", new BigDecimal("50.00"), -1)
        );
        assertThrows(
                InvalidProductException.class,
                () -> Product.create("Keyboard", "Desc", new BigDecimal("50.00"), null)
        );
    }

    @Test
    void updateDetailsShouldKeepOriginalStateWhenValidationFails() {
        Product product = Product.create("Monitor", "4K", new BigDecimal("400.00"), 3);

        assertThrows(
                InvalidProductException.class,
                () -> product.updateDetails("New Name", "New Desc", BigDecimal.ZERO, 5, ProductStatus.INACTIVE)
        );

        assertEquals("Monitor", product.getName());
        assertEquals("4K", product.getDescription());
        assertEquals(new BigDecimal("400.00"), product.getPrice());
        assertEquals(3, product.getStock());
        assertEquals(ProductStatus.ACTIVE, product.getStatus());
    }

    @Test
    void updateDetailsShouldApplyValidChanges() {
        Product product = Product.create("Monitor", "4K", new BigDecimal("400.00"), 3);

        product.updateDetails("Monitor OLED", "4K HDR", new BigDecimal("650.00"), 8, ProductStatus.INACTIVE);

        assertEquals("Monitor OLED", product.getName());
        assertEquals("4K HDR", product.getDescription());
        assertEquals(new BigDecimal("650.00"), product.getPrice());
        assertEquals(8, product.getStock());
        assertEquals(ProductStatus.INACTIVE, product.getStatus());
    }

    @Test
    void attachAndRemoveImageShouldUpdateImageKey() {
        Product product = Product.create("Webcam", null, new BigDecimal("80.00"), 2);

        product.attachImage("products/123/abc.png");
        assertTrue(product.hasImage());
        assertEquals("products/123/abc.png", product.getImageKey());

        product.removeImage();
        assertFalse(product.hasImage());
        assertNull(product.getImageKey());
    }

    @Test
    void attachImageShouldRejectBlankKey() {
        Product product = Product.create("Webcam", null, new BigDecimal("80.00"), 2);

        assertThrows(InvalidImageException.class, () -> product.attachImage("   "));
    }
}
