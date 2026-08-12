package com.example.fourmemory.statistical;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.statistical")
public record StatisticalProperties(
        String method,
        String methodVersion,
        int minimumSpecificSamples,
        double defaultAlpha,
        double defaultBeta
) {
}