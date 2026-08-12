package com.example.fourmemory.statistical;
import com.example.fourmemory.contract.MemoryType;
import java.time.Instant;
import java.util.UUID;
public record TrustSnapshot(
        UUID id,
        MemoryType memoryType,
        String scopeKey,
        double alpha,
        double beta,
        double weight,
        double effectiveSampleSize,
        String method,
        String methodVersion,
        UUID previousSnapshotId,
        String reason,
        Instant createdAt
) {
    public TrustEstimateDto toDto() {
        return new TrustEstimateDto(
                id,
                scopeKey,
                weight,
                alpha,
                beta,
                effectiveSampleSize
        );
    }
}