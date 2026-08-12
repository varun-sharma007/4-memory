package com.example.fourmemory.episodic;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.episodic")
public record EpisodicProperties(
        String embeddingUrl,
        String embeddingModel,
        int dimensions,
        int topK,
        double minimumSimilarity
) {
}