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
                        .title("Productos API")
                        .version("1.0.0")
                        .description("REST API for product and image management built with Hexagonal Architecture."));
    }
}
