package com.example.fourmemory.episodic;

import com.example.fourmemory.contract.*;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EpisodicMemoryService {

    private final EpisodicProperties properties;
    private final EmbeddingClient embeddingClient;
    private final EpisodicRepository repository;

    public EpisodicMemoryService(
            EpisodicProperties properties,
            EmbeddingClient embeddingClient,
            EpisodicRepository repository
    ) {
        this.properties = properties;
        this.embeddingClient = embeddingClient;
        this.repository = repository;
    }

    public MemoryEnvelope<EpisodicResultDto> retrieve(
            EvaluationContextDto context
    ) {
        Instant startedAt = Instant.now();
        UUID retrievalId = UUID.randomUUID();

        String embeddingText =
                buildEmbeddingText(context);

        float[] embedding =
                embeddingClient.embed(embeddingText);

        List<SimilarEpisodeDto> retrieved =
                repository.findSimilar(
                        context,
                        embedding,
                        properties.topK()
                );

        List<SimilarEpisodeDto> qualifying =
                retrieved.stream()
                        .filter(episode ->
                                episode.similarity()
                                        >= properties
                                        .minimumSimilarity()
                        )
                        .toList();

        if (qualifying.isEmpty()) {
            Instant completedAt = Instant.now();

            EpisodicResultDto abstained =
                    new EpisodicResultDto(
                            retrievalId,
                            null,
                            null,
                            List.of(
                                    "No reviewed episode met the "
                                            + "minimum similarity threshold"
                            ),
                            retrieved,
                            null,
                            Map.of(),
                            0,
                            "pgvector-hnsw-v1",
                            embeddingClient.modelVersion(),
                            List.of(),
                            "urn:provenance:episodic:"
                                    + retrievalId
                    );

            return new MemoryEnvelope<>(
                    context.requestId(),
                    context.correlationId(),
                    MemoryType.EPISODIC,
                    "episodic-service-1.0.0",
                    "pgvector-hnsw-v1",
                    ComponentStatus.ABSTAINED,
                    abstained,
                    List.of(
                            TraceEntryDto.of(
                                    "EPISODIC_RETRIEVAL",
                                    "Episodic Memory abstained",
                                    Map.of(
                                            "retrieved",
                                            retrieved.size(),
                                            "qualifying",
                                            0,
                                            "threshold",
                                            properties
                                                    .minimumSimilarity()
                                    )
                            )
                    ),
                    List.of(
                            "No sufficiently similar reviewed "
                                    + "cases were available"
                    ),
                    abstained.provenanceReference(),
                    startedAt,
                    completedAt,
                    Duration.between(
                            startedAt,
                            completedAt
                    ).toMillis()
            );
        }

        Map<DecisionOutcome, Long> counts =
                qualifying.stream()
                        .collect(
                                Collectors.groupingBy(
                                        episode ->
                                                DecisionOutcome.valueOf(
                                                        episode
                                                                .reviewedDecision()
                                                ),
                                        () -> new EnumMap<>(
                                                DecisionOutcome.class
                                        ),
                                        Collectors.counting()
                                )
                        );

        Map<DecisionOutcome, Double> distribution =
                new EnumMap<>(DecisionOutcome.class);

        for (DecisionOutcome outcome :
                List.of(
                        DecisionOutcome.APPROVE,
                        DecisionOutcome.NEED_MORE_INFORMATION,
                        DecisionOutcome.MANUAL_REVIEW,
                        DecisionOutcome.REJECT
                )) {
            distribution.put(
                    outcome,
                    counts.getOrDefault(outcome, 0L)
                            / (double) qualifying.size()
            );
        }

        DecisionOutcome candidate =
                distribution.entrySet()
                        .stream()
                        .max(
                                Map.Entry.comparingByValue()
                        )
                        .map(Map.Entry::getKey)
                        .orElse(
                                DecisionOutcome.MANUAL_REVIEW
                        );

        double averageSimilarity =
                qualifying.stream()
                        .mapToDouble(
                                SimilarEpisodeDto::similarity
                        )
                        .average()
                        .orElse(0.0);

        double outcomeConsistency =
                distribution.get(candidate);

        double sampleCoverage = Math.min(
                1.0,
                qualifying.size()
                        / (double) properties.topK()
        );

        double localSupport =
                averageSimilarity
                        * outcomeConsistency
                        * sampleCoverage;

        List<String> reasons = List.of(
                qualifying.size()
                        + " reviewed similar cases met the threshold",
                String.format(
                        Locale.ROOT,
                        "Average similarity was %.3f",
                        averageSimilarity
                ),
                String.format(
                        Locale.ROOT,
                        "%.1f%% of qualifying cases had outcome %s",
                        outcomeConsistency * 100.0,
                        candidate
                )
        );

        List<String> evidenceReferences =
                qualifying.stream()
                        .map(episode ->
                                "urn:episode:"
                                        + episode.episodeId()
                        )
                        .toList();

        EpisodicResultDto episodicResult =
                new EpisodicResultDto(
                        retrievalId,
                        candidate,
                        localSupport,
                        reasons,
                        qualifying,
                        averageSimilarity,
                        Map.copyOf(distribution),
                        qualifying.size(),
                        "pgvector-hnsw-v1",
                        embeddingClient.modelVersion(),
                        evidenceReferences,
                        "urn:provenance:episodic:"
                                + retrievalId
                );

        Instant completedAt = Instant.now();

        return new MemoryEnvelope<>(
                context.requestId(),
                context.correlationId(),
                MemoryType.EPISODIC,
                "episodic-service-1.0.0",
                "pgvector-hnsw-v1",
                ComponentStatus.COMPLETED,
                episodicResult,
                List.of(
                        TraceEntryDto.of(
                                "EPISODIC_RETRIEVAL",
                                "Retrieved reviewed episodes using "
                                        + "pgvector cosine similarity",
                                Map.of(
                                        "retrievalId",
                                        retrievalId,
                                        "qualifyingCount",
                                        qualifying.size(),
                                        "candidateOutcome",
                                        candidate,
                                        "localSupport",
                                        localSupport
                                )
                        )
                ),
                List.of(),
                episodicResult.provenanceReference(),
                startedAt,
                completedAt,
                Duration.between(
                        startedAt,
                        completedAt
                ).toMillis()
        );
    }

    public UUID saveReviewedEpisode(
            EvaluationContextDto context,
            DecisionOutcome systemDecision,
            DecisionOutcome reviewedDecision,
            String reviewer,
            String reason,
            List<String> evidence,
            Map<String, String> componentVersions
    ) {
        UUID episodeId = UUID.randomUUID();

        float[] embedding = embeddingClient.embed(
                buildEmbeddingText(context)
        );

        repository.save(
                new ReviewedEpisodeCommand(
                        episodeId,
                        context,
                        systemDecision,
                        reviewedDecision,
                        reviewer,
                        reason,
                        evidence,
                        componentVersions,
                        embeddingClient.modelVersion(),
                        embedding,
                        Instant.now()
                )
        );

        return episodeId;
    }

    private String buildEmbeddingText(
            EvaluationContextDto context
    ) {
        return String.join(
                " ",
                context.productCode(),
                context.claimType(),
                context.intent(),
                context.description(),
                "claim amount",
                context.claimedAmount().toPlainString(),
                "policy active",
                context.policyActive().toString(),
                "documents",
                context.documents()
                        .stream()
                        .map(document ->
                                document.type()
                                        + ":"
                                        + document.present()
                                        + ":"
                                        + document.verified()
                        )
                        .collect(
                                Collectors.joining(" ")
                        )
        );
    }
}