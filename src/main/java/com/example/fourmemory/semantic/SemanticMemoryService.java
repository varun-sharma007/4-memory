package com.example.fourmemory.semantic;

import com.example.fourmemory.contract.*;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SemanticMemoryService {

    private static final String NS =
            "http://example.com/insurance#";

    private final HermitClaimReasoner reasoner;
    private final FusekiClient fusekiClient;

    public SemanticMemoryService(
            HermitClaimReasoner reasoner,
            FusekiClient fusekiClient
    ) {
        this.reasoner = reasoner;
        this.fusekiClient = fusekiClient;
    }

    public MemoryEnvelope<SemanticResultDto> evaluate(
            EvaluationContextDto context
    ) {
        Instant startedAt = Instant.now();
        List<TraceEntryDto> trace = new ArrayList<>();

        ReasonedClaimGraph reasonedGraph =
                reasoner.reason(context);

        String graphUri =
                "http://example.com/graph/evaluation/"
                        + sanitize(context.requestId());

        fusekiClient.putGraph(
                graphUri,
                reasonedGraph.turtle()
        );

        trace.add(TraceEntryDto.of(
                "SEMANTIC_REASONING",
                "HermiT classified the request-specific claim graph",
                Map.of(
                        "assertedTypes",
                        reasonedGraph.assertedTypes(),
                        "inferredTypes",
                        reasonedGraph.inferredTypes()
                )
        ));

        JsonNode result = fusekiClient.select(
                buildFactQuery(
                        graphUri,
                        context.claimId(),
                        context.policyId()
                )
        );

        Map<String, Object> factValues =
                readFactValues(result);

        List<String> reasons = buildReasons(
                context,
                reasonedGraph
        );

        double localSupport =
                calculateLocalSupport(
                        context,
                        factValues,
                        reasonedGraph
                );

        trace.add(TraceEntryDto.of(
                "SEMANTIC_SPARQL",
                "Queried materialized request facts through SPARQL",
                Map.of(
                        "namedGraph", graphUri,
                        "factValues", factValues
                )
        ));

        SemanticResultDto semanticResult =
                new SemanticResultDto(
                        reasonedGraph.assertedTypes(),
                        reasonedGraph.inferredTypes(),
                        combineTypes(reasonedGraph),
                        List.of(),
                        localSupport,
                        reasons,
                        "insurance-ontology-1.0.0",
                        graphUri,
                        List.of(
                                graphUri,
                                "urn:claim:" + context.claimId(),
                                "urn:policy:" + context.policyId()
                        ),
                        "urn:provenance:semantic:"
                                + context.requestId(),
                        factValues
                );

        Instant completedAt = Instant.now();

        return new MemoryEnvelope<>(
                context.requestId(),
                context.correlationId(),
                MemoryType.SEMANTIC,
                "semantic-service-1.0.0",
                "insurance-ontology-1.0.0",
                ComponentStatus.COMPLETED,
                semanticResult,
                trace,
                List.of(),
                semanticResult.provenanceReference(),
                startedAt,
                completedAt,
                Duration.between(
                        startedAt,
                        completedAt
                ).toMillis()
        );
    }

    private String buildFactQuery(
            String graphUri,
            String claimId,
            String policyId
    ) {
        return """
                PREFIX rdf:
                    <http://www.w3.org/1999/02/22-rdf-syntax-ns#>
                PREFIX ins:
                    <http://example.com/insurance#>

                SELECT DISTINCT
                    ?type
                    ?amount
                    ?active
                    ?remainingAmount
                    ?documentType
                WHERE {
                    GRAPH <%s> {
                        <%sclaim/%s> rdf:type ?type ;
                            ins:claimAmount ?amount ;
                            ins:hasPolicy <%spolicy/%s> .

                        <%spolicy/%s>
                            ins:policyActive ?active ;
                            ins:remainingInsuredAmount
                                ?remainingAmount .

                        OPTIONAL {
                            <%sclaim/%s>
                                ins:hasDocument ?document .

                            ?document rdf:type ?documentType .
                        }
                    }
                }
                """.formatted(
                graphUri,
                NS,
                claimId,
                NS,
                policyId,
                NS,
                policyId,
                NS,
                claimId
        );
    }

    private Map<String, Object> readFactValues(
            JsonNode response
    ) {
        Map<String, Object> values =
                new LinkedHashMap<>();

        List<String> types = new ArrayList<>();
        List<String> documentTypes = new ArrayList<>();

        JsonNode bindings =
                response.path("results").path("bindings");

        for (JsonNode binding : bindings) {
            addDistinct(
                    types,
                    binding.path("type")
                            .path("value")
                            .asText(null)
            );

            addDistinct(
                    documentTypes,
                    binding.path("documentType")
                            .path("value")
                            .asText(null)
            );

            if (binding.has("amount")) {
                values.put(
                        "claimAmount",
                        binding.path("amount")
                                .path("value")
                                .decimalValue()
                );
            }

            if (binding.has("active")) {
                values.put(
                        "policyActive",
                        binding.path("active")
                                .path("value")
                                .asBoolean()
                );
            }

            if (binding.has("remainingAmount")) {
                values.put(
                        "remainingInsuredAmount",
                        binding.path("remainingAmount")
                                .path("value")
                                .decimalValue()
                );
            }
        }

        values.put("claimTypes", types);
        values.put("documentTypes", documentTypes);

        return values;
    }

    private List<String> buildReasons(
            EvaluationContextDto context,
            ReasonedClaimGraph reasoned
    ) {
        List<String> reasons = new ArrayList<>();

        reasons.add(
                "Claim was classified as "
                        + shortName(
                        reasoned.assertedTypes().get(0)
                )
        );

        for (String inferredType :
                reasoned.inferredTypes()) {
            reasons.add(
                    "HermiT inferred superclass "
                            + shortName(inferredType)
            );
        }

        if (context.policyActive()) {
            reasons.add(
                    "Policy is asserted as active"
            );
        } else {
            reasons.add(
                    "Policy is asserted as inactive"
            );
        }

        return List.copyOf(reasons);
    }

    private double calculateLocalSupport(
            EvaluationContextDto context,
            Map<String, Object> facts,
            ReasonedClaimGraph reasoned
    ) {
        double score = 0.0;

        if (!reasoned.assertedTypes().isEmpty()) {
            score += 0.30;
        }

        if (!reasoned.inferredTypes().isEmpty()) {
            score += 0.25;
        }

        if (facts.containsKey("policyActive")) {
            score += 0.20;
        }

        if (facts.containsKey("claimAmount")) {
            score += 0.15;
        }

        if (!context.sourceReferences().isEmpty()) {
            score += 0.10;
        }

        return Math.min(1.0, score);
    }

    private List<String> combineTypes(
            ReasonedClaimGraph graph
    ) {
        List<String> types = new ArrayList<>();
        types.addAll(graph.assertedTypes());
        types.addAll(graph.inferredTypes());
        return List.copyOf(types);
    }

    private void addDistinct(
            List<String> values,
            String value
    ) {
        if (value != null && !values.contains(value)) {
            values.add(value);
        }
    }

    private String shortName(String uri) {
        int position = Math.max(
                uri.lastIndexOf('#'),
                uri.lastIndexOf('/')
        );

        return position >= 0
                ? uri.substring(position + 1)
                : uri;
    }

    private String sanitize(String value) {
        return value.replaceAll(
                "[^A-Za-z0-9._-]",
                "_"
        );
    }
}