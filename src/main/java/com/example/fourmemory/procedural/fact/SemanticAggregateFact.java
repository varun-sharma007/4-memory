package com.example.fourmemory.procedural.fact;

import java.util.List;

public final class SemanticAggregateFact {

    private final List<String> classifications;
    private final double localSupport;
    private final String graphReference;

    public SemanticAggregateFact(
            List<String> classifications,
            double localSupport,
            String graphReference
    ) {
        this.classifications = List.copyOf(classifications);
        this.localSupport = localSupport;
        this.graphReference = graphReference;
    }

    public List<String> getClassifications() {
        return classifications;
    }

    public double getLocalSupport() {
        return localSupport;
    }

    public String getGraphReference() {
        return graphReference;
    }

    public boolean hasClassification(String suffix) {
        return classifications.stream()
                .anyMatch(value -> value.endsWith(suffix));
    }
}