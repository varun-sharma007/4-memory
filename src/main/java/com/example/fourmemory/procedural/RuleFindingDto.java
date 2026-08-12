package com.example.fourmemory.procedural;

import com.example.fourmemory.contract.EnforcementMode;

import java.util.Map;

public record RuleFindingDto(
        String ruleKey,
        String code,
        String message,
        String severity,
        EnforcementMode enforcementMode,
        boolean blocking,
        Map<String, Object> evidence
) {
}