package com.example.fourmemory.fusion;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.fusion")
public record FusionProperties(
        String policyVersion,
        double highConflictThreshold,
        double dependencyDiscount
) {
}