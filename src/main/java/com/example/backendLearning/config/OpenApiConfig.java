package com.example.backendLearning.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Spring Boot Backend Lab API")
                        .version("1.0.0")
                        .description("Production-oriented REST API practice laboratory implementing CRUD, advanced pagination, specifications, and clean architecture.")
                        .contact(new Contact().name("Backend Learning").email("admin@example.com"))
                        .license(new License().name("Apache 2.0")));
    }
}
