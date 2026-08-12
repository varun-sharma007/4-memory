package com.example.fourmemory.contract;

import java.time.Instant;
import java.util.Map;

public record TraceEntryDto(
        String stage,
        String message,
        Map<String, Object> details,
        Instant timestamp
) {
    public static TraceEntryDto of(
            String stage,
            String message,
            Map<String, Object> details
    ) {
        return new TraceEntryDto(
                stage,
                message,
                details == null ? Map.of() : Map.copyOf(details),
                Instant.now()
        );
    }
}