package com.example.fourmemory.semantic;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.semantic")
public record SemanticProperties(
        String fusekiUrl,
        String dataset,
        String username,
        String password,
        String ontologyResource,
        String ontologyGraph
) {
}