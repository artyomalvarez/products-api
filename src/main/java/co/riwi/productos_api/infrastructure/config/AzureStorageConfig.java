package co.riwi.productos_api.infrastructure.config;

import co.riwi.productos_api.domain.port.out.ImageStoragePort;
import co.riwi.productos_api.infrastructure.adapter.out.storage.AzureBlobImageStorageAdapter;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!local")
@EnableConfigurationProperties(AzureStorageProperties.class)
public class AzureStorageConfig {

    @Bean
    public BlobContainerClient blobContainerClient(AzureStorageProperties properties) {
        if (properties.connectionString() == null || properties.connectionString().isBlank()) {
            throw new IllegalStateException("AZURE_STORAGE_CONNECTION_STRING must be configured.");
        }
        String containerName = (properties.containerName() == null || properties.containerName().isBlank())
                ? "product-images"
                : properties.containerName().trim();

        BlobServiceClient serviceClient = new BlobServiceClientBuilder()
                .connectionString(properties.connectionString())
                .buildClient();

        BlobContainerClient containerClient = serviceClient.getBlobContainerClient(containerName);
        containerClient.createIfNotExists();
        return containerClient;
    }

    @Bean
    public ImageStoragePort azureBlobImageStoragePort(BlobContainerClient blobContainerClient) {
        return new AzureBlobImageStorageAdapter(blobContainerClient);
    }
}
