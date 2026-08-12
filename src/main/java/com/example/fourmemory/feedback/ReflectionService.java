package com.example.fourmemory.feedback;

import com.example.fourmemory.api.ReviewResponseDto;
import com.example.fourmemory.contract.*;
import com.example.fourmemory.episodic.EpisodicMemoryService;
import com.example.fourmemory.fusion.MemoryTraceSummaryDto;
import com.example.fourmemory.orchestration.*;
import com.example.fourmemory.statistical.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class ReflectionService {

    private final EvaluationBundleRepository bundleRepository;
    private final HumanReviewRepository reviewRepository;
    private final FeedbackRepository feedbackRepository;
    private final GovernanceProposalRepository proposalRepository;
    private final FeedbackAlignmentEvaluator alignmentEvaluator;
    private final EpisodicMemoryService episodicMemory;
    private final StatisticalMemoryService statisticalMemory;
    private final TrustScopeResolver scopeResolver;

    public ReflectionService(
            EvaluationBundleRepository bundleRepository,
            HumanReviewRepository reviewRepository,
            FeedbackRepository feedbackRepository,
            GovernanceProposalRepository proposalRepository,
            FeedbackAlignmentEvaluator alignmentEvaluator,
            EpisodicMemoryService episodicMemory,
            StatisticalMemoryService statisticalMemory,
            TrustScopeResolver scopeResolver
    ) {
        this.bundleRepository = bundleRepository;
        this.reviewRepository = reviewRepository;
        this.feedbackRepository = feedbackRepository;
        this.proposalRepository = proposalRepository;
        this.alignmentEvaluator = alignmentEvaluator;
        this.episodicMemory = episodicMemory;
        this.statisticalMemory = statisticalMemory;
        this.scopeResolver = scopeResolver;
    }

    public ReviewResponseDto review(
            HumanReviewRequestDto request
    ) {
        StoredEvaluationBundle stored =
                bundleRepository.findByDecisionId(
                        request.decisionId()
                );

        var response = stored.response();
        var context = stored.context();
        var decision = response.decision();

        reviewRepository.save(
                request,
                decision.decision()
        );

        List<MemoryContributionFeedbackDto> contributions =
                alignmentEvaluator.evaluate(
                        decision.trace().memorySummaries(),
                        request.reviewedDecision()
                );

        UUID feedbackId = UUID.randomUUID();

        DecisionFeedbackDto feedback =
                new DecisionFeedbackDto(
                        feedbackId,
                        decision.decisionId(),
                        context.requestId(),
                        decision.decision(),
                        request.reviewedDecision(),
                        request.accepted(),
                        request.reviewer(),
                        request.reason(),
                        contributions,
                        stored.fusionInput()
                                .trustSnapshotIds(),
                        Instant.now(),
                        "urn:provenance:feedback:"
                                + feedbackId
                );

        UUID episodeId =
                episodicMemory.saveReviewedEpisode(
                        context,
                        decision.decision(),
                        request.reviewedDecision(),
                        request.reviewer(),
                        request.reason(),
                        decision.trace().evidenceUsed(),
                        decision.trace().componentVersions()
                );

        Map<String, TrustEstimateDto> updatedTrust =
                updateTrust(
                        feedback,
                        context
                );

        UUID semanticProposalId = null;
        UUID proceduralProposalId = null;

        MemoryContributionFeedbackDto semanticFeedback =
                find(
                        contributions,
                        MemoryType.SEMANTIC
                );

        if (semanticFeedback != null
                && semanticFeedback.alignment()
                == Alignment.NOT_ALIGNED) {
            semanticProposalId =
                    proposalRepository.semanticProposal(
                            decision.decisionId(),
                            "Review indicates a possible semantic "
                                    + "fact or classification mismatch.",
                            Map.of(
                                    "requestId",
                                    context.requestId(),
                                    "reviewedDecision",
                                    request.reviewedDecision(),
                                    "semanticCandidate",
                                    semanticFeedback
                                            .candidateOutcome()
                            )
                    );
        }

        MemoryContributionFeedbackDto proceduralFeedback =
                find(
                        contributions,
                        MemoryType.PROCEDURAL
                );

        if (proceduralFeedback != null
                && proceduralFeedback.alignment()
                == Alignment.NOT_ALIGNED) {
            proceduralProposalId =
                    proposalRepository.proceduralProposal(
                            decision.decisionId(),
                            "RULE_FALSE_POSITIVE",
                            "Review indicates a possible procedural "
                                    + "rule or heuristic mismatch.",
                            Map.of(
                                    "requestId",
                                    context.requestId(),
                                    "reviewedDecision",
                                    request.reviewedDecision(),
                                    "proceduralCandidate",
                                    proceduralFeedback
                                            .candidateOutcome(),
                                    "rules",
                                    response.procedural()
                                            .result()
                                            .businessRulesUsed()
                            )
                    );
        }

        feedbackRepository.save(
                feedback,
                "PROCESSED"
        );

        feedbackRepository.addOutboxEvent(
                feedbackId,
                "DECISION_REVIEWED",
                feedback
        );

        return new ReviewResponseDto(
                feedbackId,
                decision.decisionId(),
                request.reviewedDecision(),
                episodeId,
                Map.copyOf(updatedTrust),
                semanticProposalId,
                proceduralProposalId,
                "PROCESSED"
        );
    }

    private Map<String, TrustEstimateDto> updateTrust(
            DecisionFeedbackDto feedback,
            EvaluationContextDto context
    ) {
        Map<String, TrustEstimateDto> results =
                new LinkedHashMap<>();

        String scope =
                scopeResolver.exactScope(context);

        for (MemoryContributionFeedbackDto contribution :
                feedback.memoryContributions()) {

            if (contribution.memoryType()
                    == MemoryType.STATISTICAL) {
                continue;
            }

            TrustSnapshot snapshot =
                    statisticalMemory.recordObservation(
                            new TrustObservationCommand(
                                    feedback.feedbackId(),
                                    feedback.decisionId(),
                                    contribution.memoryType(),
                                    scope,
                                    contribution.alignment(),
                                    contribution.dependent(),
                                    feedback.reason()
                            )
                    );

            results.put(
                    contribution.memoryType().name(),
                    snapshot.toDto()
            );
        }

        return results;
    }

    private MemoryContributionFeedbackDto find(
            List<MemoryContributionFeedbackDto> values,
            MemoryType memoryType
    ) {
        return values.stream()
                .filter(value ->
                        value.memoryType() == memoryType
                )
                .findFirst()
                .orElse(null);
    }
}