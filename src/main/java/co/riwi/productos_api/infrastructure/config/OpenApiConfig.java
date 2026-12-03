package co.riwi.productos_api.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI productosOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Productos")
                        .version("1.0.0")
                        .description("API REST para la gestión de productos e imágenes con Arquitectura Hexagonal."));
    }
}
