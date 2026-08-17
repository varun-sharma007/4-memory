package com.example.fourmemory.feedback;

import com.example.fourmemory.contract.DecisionOutcome;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class HumanReviewRepository {

    private final JdbcTemplate jdbcTemplate;

    public HumanReviewRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(
            HumanReviewRequestDto request,
            DecisionOutcome systemDecision
    ) {
        try {
            jdbcTemplate.update(
                    """
                    INSERT INTO fusion.human_review (
                        decision_id,
                        system_decision,
                        reviewed_decision,
                        accepted,
                        reviewer,
                        reason
                    )
                    VALUES (?, ?, ?, ?, ?, ?)
                    """,
                    request.decisionId(),
                    systemDecision == null
                            ? null
                            : systemDecision.name(),
                    request.reviewedDecision().name(),
                    request.accepted(),
                    request.reviewer(),
                    request.reason()
            );
        } catch (DuplicateKeyException exception) {
            throw new IllegalStateException(
                    "This decision has already been reviewed.",
                    exception
            );
        }
    }
}