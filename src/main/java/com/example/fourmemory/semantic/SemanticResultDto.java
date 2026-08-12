package com.example.fourmemory.semantic;

import java.util.List;
import java.util.Map;

public record SemanticResultDto(
        List<String> assertedFacts,
        List<String> inferredFacts,
        List<String> classifications,
        List<String> findings,
        Double localSupport,
        List<String> reasons,
        String ontologyVersion,
        String namedGraphReference,
        List<String> evidenceReferences,
        String provenanceReference,
        Map<String, Object> factValues
) {
}