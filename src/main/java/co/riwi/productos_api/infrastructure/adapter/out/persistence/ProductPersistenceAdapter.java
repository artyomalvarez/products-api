package co.riwi.productos_api.infrastructure.adapter.out.persistence;

import co.riwi.productos_api.domain.model.Product;
import co.riwi.productos_api.domain.port.out.ProductRepositoryPort;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProductPersistenceAdapter implements ProductRepositoryPort {

    private final ProductJpaRepository jpaRepository;
    private final ProductMapper mapper;

    public ProductPersistenceAdapter(ProductJpaRepository jpaRepository, ProductMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Product save(Product product) {
        ProductEntity entity;
        if (product.getId() != null) {
            entity = jpaRepository.findById(product.getId())
                    .orElseGet(() -> mapper.toNewEntity(product));
            mapper.updateEntity(entity, product);
        } else {
            entity = mapper.toNewEntity(product);
        }

        ProductEntity saved = jpaRepository.saveAndFlush(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Product> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Product> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void deleteById(UUID id) {
        jpaRepository.deleteById(id);
        jpaRepository.flush();
    }
}
