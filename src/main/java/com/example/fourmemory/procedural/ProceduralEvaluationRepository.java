package com.example.fourmemory.procedural;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
public class ProceduralEvaluationRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public ProceduralEvaluationRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(
            String requestId,
            RulePackageSelection packageSelection,
            ProceduralResultDto result,
            String inputSnapshotHash,
            Instant startedAt,
            Instant completedAt
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO procedural.evaluation (
                    id,
                    request_id,
                    package_version_id,
                    status,
                    candidate_outcome,
                    heuristic_score,
                    hard_constraint,
                    input_snapshot_hash,
                    result,
                    started_at,
                    completed_at
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    CAST(? AS jsonb),
                    ?, ?
                )
                """,
                result.evaluationId(),
                requestId,
                packageSelection.packageVersionId(),
                "COMPLETED",
                result.candidateOutcome().name(),
                result.heuristicScore(),
                result.hasHardFindings(),
                inputSnapshotHash,
                json(result),
                Timestamp.from(startedAt),
                Timestamp.from(completedAt)
        );
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to serialize procedural result",
                    exception
            );
        }
    }
}