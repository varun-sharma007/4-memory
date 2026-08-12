package com.example.fourmemory.semantic;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
public class FusekiOntologyInitializer {

    private final SemanticProperties properties;
    private final FusekiClient fusekiClient;
    private final ResourceLoader resourceLoader;

    public FusekiOntologyInitializer(
            SemanticProperties properties,
            FusekiClient fusekiClient,
            ResourceLoader resourceLoader
    ) {
        this.properties = properties;
        this.fusekiClient = fusekiClient;
        this.resourceLoader = resourceLoader;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initialize() {
        RuntimeException lastFailure = null;

        for (int attempt = 1; attempt <= 30; attempt++) {
            try {
                byte[] bytes = resourceLoader
                        .getResource(
                                properties.ontologyResource()
                        )
                        .getInputStream()
                        .readAllBytes();

                String turtle = new String(
                        bytes,
                        StandardCharsets.UTF_8
                );

                fusekiClient.putGraph(
                        properties.ontologyGraph(),
                        turtle
                );

                return;
            } catch (Exception exception) {
                lastFailure = new IllegalStateException(
                        "Fuseki initialization attempt "
                                + attempt
                                + " failed",
                        exception
                );

                sleep();
            }
        }

        throw new IllegalStateException(
                "Unable to initialize Fuseki ontology",
                lastFailure
        );
    }

    private void sleep() {
        try {
            Thread.sleep(2_000);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }
}