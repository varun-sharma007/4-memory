package com.example.fourmemory.fusion;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record FusionInputDto(
        String requestId,
        String correlationId,
        Instant evaluationTime,
        String inputSnapshotHash,
        List<FusionEvidenceDto> evidence,
        Map<String, List<String>> dependencyGraph,
        Map<String, String> componentVersions,
        List<UUID> trustSnapshotIds,
        List<String> provenanceReferences
) {
}