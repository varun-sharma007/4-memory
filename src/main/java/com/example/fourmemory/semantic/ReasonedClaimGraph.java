package com.example.fourmemory.semantic;

import java.util.List;

public record ReasonedClaimGraph(
        String turtle,
        List<String> assertedTypes,
        List<String> inferredTypes
) {
}