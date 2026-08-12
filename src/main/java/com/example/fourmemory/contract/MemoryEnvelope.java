package com.example.fourmemory.contract;

import java.time.Instant;
import java.util.List;

public record MemoryEnvelope<T>(
        String requestId,
        String correlationId,
        MemoryType memoryType,
        String componentVersion,
        String dataVersion,
        ComponentStatus status,
        T result,
        List<TraceEntryDto> trace,
        List<String> warnings,
        String provenanceReference,
        Instant startedAt,
        Instant completedAt,
        long durationMs
) {
    public MemoryEnvelope {
        trace = trace == null ? List.of() : List.copyOf(trace);
        warnings = warnings == null
                ? List.of()
                : List.copyOf(warnings);
    }
}