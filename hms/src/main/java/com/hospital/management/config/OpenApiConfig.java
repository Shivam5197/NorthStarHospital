package com.hospital.management.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI hospitalOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Northstar Hospital Management API")
                .version("1.0.0")
                .description("Session-authenticated REST API for the hospital platform. "
                        + "Payment gateway field names are isolated in GatewayPayloadMapper."));
    }
}
