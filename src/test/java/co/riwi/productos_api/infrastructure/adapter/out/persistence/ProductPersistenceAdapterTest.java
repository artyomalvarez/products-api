package co.riwi.productos_api.infrastructure.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.model.ProductStatus;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({ProductPersistenceAdapter.class, ProductMapper.class})
class ProductPersistenceAdapterTest {

    @Autowired
    private ProductPersistenceAdapter adapter;

    @Test
    void saveShouldPersistProductAndPopulateIdAndTimestamps() {
        Product created = Product.create("Mechanical Keyboard", "RGB", new BigDecimal("149.99"), 15);

        Product saved = adapter.save(created);

        assertNotNull(saved.getId());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());
        assertEquals("Mechanical Keyboard", saved.getName());
        assertEquals("RGB", saved.getDescription());
        assertEquals(new BigDecimal("149.99"), saved.getPrice());
        assertEquals(15, saved.getStock());
        assertEquals(ProductStatus.ACTIVE, saved.getStatus());
    }

    @Test
    void saveShouldUpdateExistingProductAndPreserveCreatedAt() {
        Product saved = adapter.save(Product.create("Mouse", "Wired", new BigDecimal("29.99"), 10));

        saved.updateDetails("Mouse Pro", "Wireless", new BigDecimal("59.99"), 20, ProductStatus.INACTIVE);
        saved.attachImage("products/" + saved.getId() + "/img.png");

        Product updated = adapter.save(saved);

        assertEquals(saved.getId(), updated.getId());
        assertEquals("Mouse Pro", updated.getName());
        assertEquals("Wireless", updated.getDescription());
        assertEquals(new BigDecimal("59.99"), updated.getPrice());
        assertEquals(20, updated.getStock());
        assertEquals(ProductStatus.INACTIVE, updated.getStatus());
        assertEquals("products/" + saved.getId() + "/img.png", updated.getImageKey());
        assertEquals(saved.getCreatedAt(), updated.getCreatedAt());
        assertNotNull(updated.getUpdatedAt());
    }

    @Test
    void findAllAndDeleteByIdShouldWorkAgainstMigratedSchema() {
        Product first = adapter.save(Product.create("Item 1", null, new BigDecimal("10.00"), 1));
        Product second = adapter.save(Product.create("Item 2", "Desc", new BigDecimal("20.00"), 2));

        List<Product> all = adapter.findAll();
        assertEquals(2, all.size());

        adapter.deleteById(first.getId());

        assertEquals(Optional.empty(), adapter.findById(first.getId()));
        assertTrue(adapter.findById(second.getId()).isPresent());
    }
}
