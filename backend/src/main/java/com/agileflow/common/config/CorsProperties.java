package com.agileflow.common.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Allowed browser origins, from {@code agileflow.cors.allowed-origins} (env {@code CORS_ALLOWED_ORIGINS}). */
@ConfigurationProperties(prefix = "agileflow.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
