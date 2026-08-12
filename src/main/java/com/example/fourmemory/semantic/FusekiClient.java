package com.example.fourmemory.semantic;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Component
public class FusekiClient {

    private final SemanticProperties properties;
    private final WebClient webClient;

    public FusekiClient(
            SemanticProperties properties,
            WebClient.Builder builder
    ) {
        this.properties = properties;

        this.webClient = builder
                .baseUrl(properties.fusekiUrl())
                .defaultHeaders(headers ->
                        headers.setBasicAuth(
                                properties.username(),
                                properties.password()
                        )
                )
                .build();
    }

    public void putGraph(
            String graphUri,
            String turtle
    ) {
        String encodedGraph = URLEncoder.encode(
                graphUri,
                StandardCharsets.UTF_8
        );

        webClient.put()
                .uri(
                        "/"
                                + properties.dataset()
                                + "/data?graph="
                                + encodedGraph
                )
                .contentType(
                        MediaType.valueOf("text/turtle")
                )
                .bodyValue(turtle)
                .retrieve()
                .toBodilessEntity()
                .block(Duration.ofSeconds(20));
    }

    public JsonNode select(String sparql) {
        String form = "query=" + URLEncoder.encode(
                sparql,
                StandardCharsets.UTF_8
        );

        return webClient.post()
                .uri(
                        "/"
                                + properties.dataset()
                                + "/query"
                )
                .contentType(
                        MediaType.APPLICATION_FORM_URLENCODED
                )
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(form)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .block(Duration.ofSeconds(20));
    }
}