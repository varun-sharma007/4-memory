package com.example.fourmemory.statistical;

import com.example.fourmemory.contract.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
public class StatisticalMemoryService {

    private final StatisticalProperties properties;
    private final StatisticalRepository repository;
    private final TrustScopeResolver scopeResolver;

    public StatisticalMemoryService(
            StatisticalProperties properties,
            StatisticalRepository repository,
            TrustScopeResolver scopeResolver
    ) {
        this.properties = properties;
        this.repository = repository;
        this.scopeResolver = scopeResolver;
    }

    public MemoryEnvelope<StatisticalResultDto> getTrust(
            EvaluationContextDto context
    ) {
        Instant startedAt = Instant.now();
        String requestedScope =
                scopeResolver.exactScope(context);

        ResolvedTrust semantic =
                resolve(
                        MemoryType.SEMANTIC,
                        context
                );

        ResolvedTrust episodic =
                resolve(
                        MemoryType.EPISODIC,
                        context
                );

        ResolvedTrust procedural =
                resolve(
                        MemoryType.PROCEDURAL,
                        context
                );

        UUID groupId = UUID.randomUUID();

        List<String> reasons = List.of(
                describeResolution(
                        MemoryType.SEMANTIC,
                        semantic
                ),
                describeResolution(
                        MemoryType.EPISODIC,
                        episodic
                ),
                describeResolution(
                        MemoryType.PROCEDURAL,
                        procedural
                )
        );

        boolean fallbackUsed =
                semantic.fallbackUsed()
                        || episodic.fallbackUsed()
                        || procedural.fallbackUsed();

        String selectedScope =
                selectedScopeSummary(
                        semantic,
                        episodic,
                        procedural
                );

        StatisticalResultDto result =
                new StatisticalResultDto(
                        groupId,
                        requestedScope,
                        selectedScope,
                        fallbackUsed,
                        properties.method(),
                        properties.methodVersion(),
                        semantic.snapshot().toDto(),
                        episodic.snapshot().toDto(),
                        procedural.snapshot().toDto(),
                        reasons,
                        Instant.now(),
                        "urn:provenance:statistical:"
                                + groupId
                );

        Instant completedAt = Instant.now();

        return new MemoryEnvelope<>(
                context.requestId(),
                context.correlationId(),
                MemoryType.STATISTICAL,
                "statistical-service-1.0.0",
                groupId.toString(),
                ComponentStatus.COMPLETED,
                result,
                List.of(
                        TraceEntryDto.of(
                                "TRUST_RESOLUTION",
                                "Resolved contextual dynamic trust",
                                Map.of(
                                        "requestedScope",
                                        requestedScope,
                                        "semanticScope",
                                        semantic.snapshot()
                                                .scopeKey(),
                                        "episodicScope",
                                        episodic.snapshot()
                                                .scopeKey(),
                                        "proceduralScope",
                                        procedural.snapshot()
                                                .scopeKey()
                                )
                        )
                ),
                fallbackUsed
                        ? List.of(
                        "One or more memory sources used "
                                + "a fallback trust scope"
                )
                        : List.of(),
                result.provenanceReference(),
                startedAt,
                completedAt,
                Duration.between(
                        startedAt,
                        completedAt
                ).toMillis()
        );
    }

    @Transactional
    public TrustSnapshot recordObservation(
            TrustObservationCommand command
    ) {
        TrustSnapshot current =
                repository.findLatest(
                        command.memoryType(),
                        command.requestedScope()
                );

        if (current == null) {
            current = repository.findLatest(
                    command.memoryType(),
                    "GLOBAL"
            );
        }

        if (current == null) {
            current = repository.saveSnapshot(
                    command.memoryType(),
                    "GLOBAL",
                    properties.defaultAlpha(),
                    properties.defaultBeta(),
                    properties.method(),
                    properties.methodVersion(),
                    null,
                    "Automatically created bootstrap prior"
            );
        }

        double[] increments =
                incrementsFor(command);

        repository.saveObservation(
                command,
                current.scopeKey(),
                increments[0],
                increments[1]
        );

        double nextAlpha =
                current.alpha() + increments[0];

        double nextBeta =
                current.beta() + increments[1];

        return repository.saveSnapshot(
                command.memoryType(),
                command.requestedScope(),
                nextAlpha,
                nextBeta,
                properties.method(),
                properties.methodVersion(),
                current.id(),
                command.reason()
        );
    }

    private ResolvedTrust resolve(
            MemoryType memoryType,
            EvaluationContextDto context
    ) {
        String exactScope =
                scopeResolver.exactScope(context);

        for (String scope :
                scopeResolver.fallbackHierarchy(context)) {
            TrustSnapshot snapshot =
                    repository.findLatest(
                            memoryType,
                            scope
                    );

            if (snapshot == null) {
                continue;
            }

            boolean exact =
                    scope.equals(exactScope);

            if (exact
                    && snapshot.effectiveSampleSize()
                    < properties.minimumSpecificSamples()) {
                continue;
            }

            return new ResolvedTrust(
                    snapshot,
                    !exact
            );
        }

        TrustSnapshot bootstrap =
                repository.saveSnapshot(
                        memoryType,
                        "GLOBAL",
                        properties.defaultAlpha(),
                        properties.defaultBeta(),
                        properties.method(),
                        properties.methodVersion(),
                        null,
                        "Runtime-created bootstrap prior"
                );

        return new ResolvedTrust(
                bootstrap,
                true
        );
    }

    private double[] incrementsFor(
            TrustObservationCommand command
    ) {
        double alpha;
        double beta;

        switch (command.alignment()) {
            case ALIGNED -> {
                alpha = 1.0;
                beta = 0.0;
            }

            case PARTIALLY_ALIGNED -> {
                alpha = 0.5;
                beta = 0.5;
            }

            case NOT_ALIGNED -> {
                alpha = 0.0;
                beta = 1.0;
            }

            case ABSTAINED,
                 NOT_APPLICABLE -> {
                alpha = 0.0;
                beta = 0.0;
            }

            default -> throw new IllegalStateException(
                    "Unsupported alignment "
                            + command.alignment()
            );
        }

        if (command.dependent()) {
            alpha *= 0.5;
            beta *= 0.5;
        }

        return new double[]{alpha, beta};
    }

    private String describeResolution(
            MemoryType memoryType,
            ResolvedTrust resolved
    ) {
        return memoryType
                + " trust "
                + String.format(
                Locale.ROOT,
                "%.3f",
                resolved.snapshot().weight()
        )
                + " selected from scope "
                + resolved.snapshot().scopeKey()
                + " with effective sample size "
                + resolved.snapshot()
                .effectiveSampleSize();
    }

    private String selectedScopeSummary(
            ResolvedTrust semantic,
            ResolvedTrust episodic,
            ResolvedTrust procedural
    ) {
        return String.join(
                " | ",
                "SEMANTIC="
                        + semantic.snapshot().scopeKey(),
                "EPISODIC="
                        + episodic.snapshot().scopeKey(),
                "PROCEDURAL="
                        + procedural.snapshot().scopeKey()
        );
    }

    private record ResolvedTrust(
            TrustSnapshot snapshot,
            boolean fallbackUsed
    ) {
    }
}