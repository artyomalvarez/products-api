package co.riwi.productos_api.infrastructure.adapter.out.persistence;

import co.riwi.productos_api.domain.model.Product;
import org.springframework.stereotype.Component;

@Component
public class ProductMapper {

    public Product toDomain(ProductEntity entity) {
        return new Product(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getPrice(),
                entity.getStock(),
                entity.getImageKey(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public ProductEntity toNewEntity(Product product) {
        return new ProductEntity(
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImageKey(),
                product.getStatus()
        );
    }

    public void updateEntity(ProductEntity target, Product source) {
        target.setName(source.getName());
        target.setDescription(source.getDescription());
        target.setPrice(source.getPrice());
        target.setStock(source.getStock());
        target.setImageKey(source.getImageKey());
        target.setStatus(source.getStatus());
    }
}
