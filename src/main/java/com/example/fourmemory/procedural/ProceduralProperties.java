package com.example.fourmemory.procedural;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.procedural")
public record ProceduralProperties(
        String packageKey,
        int maximumRuleFirings
) {
}