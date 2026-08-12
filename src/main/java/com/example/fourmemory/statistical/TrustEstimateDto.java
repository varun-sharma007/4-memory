package com.example.fourmemory.statistical;

import java.util.UUID;

public record TrustEstimateDto(
        UUID snapshotId,
        String selectedScope,
        double weight,
        double alpha,
        double beta,
        double effectiveSampleSize
) {
}