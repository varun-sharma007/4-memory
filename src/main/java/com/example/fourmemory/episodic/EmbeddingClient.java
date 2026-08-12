package com.example.fourmemory.episodic;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;

@Component
public class EmbeddingClient {

    private final EpisodicProperties properties;
    private final WebClient webClient;

    public EmbeddingClient(
            EpisodicProperties properties,
            WebClient.Builder builder
    ) {
        this.properties = properties;

        this.webClient = builder
                .baseUrl(properties.embeddingUrl())
                .build();
    }

    public float[] embed(String text) {
        EmbeddingResponse response = webClient.post()
                .uri("/v1/embeddings")
                .bodyValue(
                        new EmbeddingRequest(
                                List.of(text)
                        )
                )
                .retrieve()
                .bodyToMono(EmbeddingResponse.class)
                .block(Duration.ofSeconds(60));

        if (response == null
                || response.vectors() == null
                || response.vectors().isEmpty()) {
            throw new IllegalStateException(
                    "Embedding service returned no vector"
            );
        }

        List<Double> vector =
                response.vectors().get(0);

        if (vector.size() != properties.dimensions()) {
            throw new IllegalStateException(
                    "Expected "
                            + properties.dimensions()
                            + " embedding dimensions but received "
                            + vector.size()
            );
        }

        float[] result = new float[vector.size()];

        for (int index = 0; index < vector.size(); index++) {
            result[index] =
                    vector.get(index).floatValue();
        }

        return result;
    }

    public String modelVersion() {
        return properties.embeddingModel();
    }

    private record EmbeddingRequest(
            List<String> texts
    ) {
    }

    private record EmbeddingResponse(
            String model,
            int dimensions,
            List<List<Double>> vectors
    ) {
    }
}