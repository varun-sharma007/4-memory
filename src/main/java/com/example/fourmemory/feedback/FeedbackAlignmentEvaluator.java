package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.*;
import com.example.fourmemory.fusion.MemoryTraceSummaryDto;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FeedbackAlignmentEvaluator {

    public List<MemoryContributionFeedbackDto> evaluate(
            List<MemoryTraceSummaryDto> summaries,
            DecisionOutcome reviewedDecision
    ) {
        return summaries.stream()
                .map(summary ->
                        new MemoryContributionFeedbackDto(
                                summary.memoryType(),
                                summary.candidateOutcome(),
                                alignment(
                                        summary,
                                        reviewedDecision
                                ),
                                !summary.dependencies().isEmpty(),
                                summary.dependencies(),
                                summary.sourceVersion()
                        )
                )
                .toList();
    }

    private Alignment alignment(
            MemoryTraceSummaryDto summary,
            DecisionOutcome reviewed
    ) {
        if (summary.status()
                == ComponentStatus.ABSTAINED) {
            return Alignment.ABSTAINED;
        }

        if (summary.candidateOutcome() == null) {
            return Alignment.NOT_APPLICABLE;
        }

        if (summary.candidateOutcome() == reviewed) {
            return Alignment.ALIGNED;
        }

        if (isPartial(
                summary.candidateOutcome(),
                reviewed
        )) {
            return Alignment.PARTIALLY_ALIGNED;
        }

        return Alignment.NOT_ALIGNED;
    }

    private boolean isPartial(
            DecisionOutcome candidate,
            DecisionOutcome reviewed
    ) {
        return (
                candidate == DecisionOutcome.MANUAL_REVIEW
                        && reviewed
                        == DecisionOutcome.NEED_MORE_INFORMATION
        ) || (
                candidate
                        == DecisionOutcome.NEED_MORE_INFORMATION
                        && reviewed
                        == DecisionOutcome.MANUAL_REVIEW
        );
    }
}