package com.agileflow.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_SCHEME = "bearerAuth";

    /** Every operation needs a bearer token unless it says otherwise (the login does). */
    @Bean
    OpenAPI agileFlowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AgileFlow API")
                        .version("0.1.0")
                        .description("REST API of AgileFlow, an Agile project management application. "
                                + "Get a token with POST /api/auth/login, then use **Authorize**."))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
