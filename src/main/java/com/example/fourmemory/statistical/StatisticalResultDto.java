package com.example.fourmemory.statistical;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record StatisticalResultDto(
        UUID trustSnapshotGroupId,
        String requestedScope,
        String selectedScope,
        boolean fallbackScopeUsed,
        String calculationMethod,
        String methodVersion,
        TrustEstimateDto semanticTrust,
        TrustEstimateDto episodicTrust,
        TrustEstimateDto proceduralTrust,
        List<String> reasons,
        Instant calculatedAt,
        String provenanceReference
) {
}