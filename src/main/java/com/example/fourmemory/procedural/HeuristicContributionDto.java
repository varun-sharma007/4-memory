package com.example.fourmemory.procedural;

import java.util.List;
import java.util.Map;

public record HeuristicContributionDto(
        String factorKey,
        double configuredWeight,
        double contribution,
        List<String> dependencies,
        Map<String, Object> evidence
) {
}