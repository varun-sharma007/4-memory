package com.example.fourmemory.feedback;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.UUID;
@Repository
public class FeedbackRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public FeedbackRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(
            DecisionFeedbackDto feedback,
            String status
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO integration.feedback_event (
                    id,
                    decision_id,
                    request_id,
                    payload,
                    status
                )
                VALUES (?, ?, ?, CAST(? AS jsonb), ?)
                """,
                feedback.feedbackId(),
                feedback.decisionId(),
                feedback.requestId(),
                json(feedback),
                status
        );
    }

    public void addOutboxEvent(
            UUID aggregateId,
            String eventType,
            Object payload
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO integration.outbox_event (
                    aggregate_type,
                    aggregate_id,
                    event_type,
                    payload
                )
                VALUES (
                    'DECISION_FEEDBACK',
                    ?,
                    ?,
                    CAST(? AS jsonb)
                )
                """,
                aggregateId,
                eventType,
                json(payload)
        );
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to serialize feedback",
                    exception
            );
        }
    }
}