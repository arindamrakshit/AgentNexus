package com.agentnexus.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI agentNexusOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AgentNexus API")
                        .version("1.0.0")
                        .description("Enterprise AI Agent Communication & Intelligent Routing Platform"))
                .addSecurityItem(new SecurityRequirement().addList("AgentApiKey"))
                .components(new Components()
                        .addSecuritySchemes("AgentApiKey",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-Agent-Api-Key")));
    }
}
