package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.*;
import com.example.fourmemory.fusion.MemoryTraceSummaryDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FeedbackAlignmentEvaluatorTest {

    private final FeedbackAlignmentEvaluator evaluator =
            new FeedbackAlignmentEvaluator();

    @Test
    void marksMatchingCandidateAsAligned() {
        MemoryTraceSummaryDto summary =
                new MemoryTraceSummaryDto(
                        MemoryType.PROCEDURAL,
                        DecisionOutcome.MANUAL_REVIEW,
                        0.80,
                        0.75,
                        20.0,
                        List.of("Rule matched"),
                        List.of("urn:evidence:1"),
                        "1.0.0",
                        List.of(),
                        ComponentStatus.COMPLETED
                );

        var result = evaluator.evaluate(
                List.of(summary),
                DecisionOutcome.MANUAL_REVIEW
        );

        assertThat(result)
                .singleElement()
                .extracting(
                        MemoryContributionFeedbackDto::alignment
                )
                .isEqualTo(Alignment.ALIGNED);
    }
}