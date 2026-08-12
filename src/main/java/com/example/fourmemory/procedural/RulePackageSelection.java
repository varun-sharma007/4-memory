package com.example.fourmemory.procedural;

import java.util.Map;
import java.util.UUID;

public record RulePackageSelection(
        UUID packageVersionId,
        String packageKey,
        String version,
        String artifactChecksum,
        Map<String, Double> heuristicWeights
) {
}