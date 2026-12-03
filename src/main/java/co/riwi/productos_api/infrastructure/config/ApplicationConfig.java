package co.riwi.productos_api.infrastructure.config;

import co.riwi.productos_api.application.service.ProductService;
import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import co.riwi.productos_api.domain.port.out.ProductRepositoryPort;
import co.riwi.productos_api.infrastructure.adapter.out.storage.InMemoryImageStorageAdapter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfig {

    @Bean
    @ConditionalOnMissingBean(ImageStoragePort.class)
    public ImageStoragePort inMemoryImageStoragePort() {
        return new InMemoryImageStorageAdapter();
    }

    @Bean
    public ProductService productService(
            ProductRepositoryPort productRepositoryPort,
            ImageStoragePort imageStoragePort
    ) {
        return new ProductService(productRepositoryPort, imageStoragePort);
    }
}
