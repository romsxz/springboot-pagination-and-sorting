package com.example.pagination.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI productCatalogOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring Boot Pagination & Sorting API")
                        .description("""
                                Demonstrates industry-standard pagination and sorting patterns with Spring Boot 3.4.
                                
                                **Key features:**
                                - `PagedResponse<T>` — consistent envelope for all paginated endpoints
                                - Sort field whitelisting for security
                                - Multi-field sorting via repeated `sort` parameters
                                - Full-text search with combined filters
                                - RFC-aligned error responses
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Pagination Demo")
                                .email("demo@example.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local development server")
                ));
    }
}
