package com.lemonade.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for OpenAPI/Swagger documentation.
 * 
 * <p>Provides interactive API documentation accessible at:
 * <ul>
 *   <li>Swagger UI: http://localhost:8080/swagger-ui.html</li>
 *   <li>OpenAPI JSON: http://localhost:8080/api-docs</li>
 * </ul>
 * 
 * <p>The documentation includes:
 * <ul>
 *   <li>All REST endpoints with request/response examples</li>
 *   <li>Request parameter descriptions</li>
 *   <li>Response status codes and their meanings</li>
 *   <li>Data model schemas</li>
 * </ul>
 */
@Configuration
public class OpenApiConfig {

    /**
     * Configures the OpenAPI documentation metadata.
     * 
     * <p>Sets basic API information displayed in Swagger UI including:
     * <ul>
     *   <li>API title and description</li>
     *   <li>Version number</li>
     * </ul>
     * 
     * @return OpenAPI configuration with metadata
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Lemonade Word Frequency API")
                        .version("1.0")
                        .description("API for processing text and files to count word frequencies. " +
                                   "Supports synchronous text processing and asynchronous large file processing (up to 15GB)."));
    }
}
