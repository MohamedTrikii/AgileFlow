package com.agileflow.gateway.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** {@code agileflow.cors.allowed-origins}: comma-separated origins, e.g. {@code http://localhost:4200}. */
@ConfigurationProperties(prefix = "agileflow.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : List.copyOf(allowedOrigins);
    }
}
