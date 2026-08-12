package com.example.fourmemory.episodic;

import com.example.fourmemory.contract.*;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
public class EpisodeSeedInitializer {

    private final EpisodicRepository repository;
    private final EpisodicMemoryService episodicMemory;

    public EpisodeSeedInitializer(
            EpisodicRepository repository,
            EpisodicMemoryService episodicMemory
    ) {
        this.repository = repository;
        this.episodicMemory = episodicMemory;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seed() {
        if (repository.count() > 0) {
            return;
        }

        save(
                "EP-001",
                "High-value hospitalization claim with "
                        + "missing discharge summary",
                new BigDecimal("150000"),
                false,
                DecisionOutcome.MANUAL_REVIEW
        );

        save(
                "EP-002",
                "Hospitalization claim with active policy "
                        + "and complete documents",
                new BigDecimal("45000"),
                true,
                DecisionOutcome.APPROVE
        );

        save(
                "EP-003",
                "Large hospitalization claim with incomplete "
                        + "medical evidence",
                new BigDecimal("175000"),
                false,
                DecisionOutcome.MANUAL_REVIEW
        );

        save(
                "EP-004",
                "Hospitalization claim rejected after policy "
                        + "coverage validation",
                new BigDecimal("85000"),
                true,
                DecisionOutcome.REJECT
        );

        save(
                "EP-005",
                "High-value hospital claim escalated for "
                        + "manual verification",
                new BigDecimal("130000"),
                false,
                DecisionOutcome.MANUAL_REVIEW
        );
    }

    private void save(
            String claimId,
            String description,
            BigDecimal amount,
            boolean documentComplete,
            DecisionOutcome outcome
    ) {
        EvaluationContextDto context =
                new EvaluationContextDto(
                        "SEED-REQUEST-" + claimId,
                        "SEED-CORRELATION-" + claimId,
                        Instant.now(),
                        "DEMO",
                        "IN",
                        "HEALTH-GOLD",
                        "INDIVIDUAL",
                        "HOSPITALIZATION",
                        claimId,
                        "POLICY-" + claimId,
                        "CLAIM_ELIGIBILITY",
                        LocalDate.now().minusYears(1),
                        LocalDate.now().minusDays(15),
                        true,
                        amount,
                        new BigDecimal("500000"),
                        description,
                        List.of(
                                new DocumentFactDto(
                                        "DISCHARGE_SUMMARY",
                                        documentComplete,
                                        documentComplete
                                )
                        ),
                        Map.of("seed", true),
                        Map.of("source", "SEED"),
                        "seed-hash-" + claimId
                );

        episodicMemory.saveReviewedEpisode(
                context,
                null,
                outcome,
                "seed-loader",
                "PoC reviewed episode seed",
                List.of("urn:seed:" + claimId),
                Map.of(
                        "semantic", "1.0.0",
                        "episodic", "1.0.0",
                        "procedural", "1.0.0"
                )
        );
    }
}