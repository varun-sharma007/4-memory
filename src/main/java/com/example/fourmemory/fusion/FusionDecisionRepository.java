package com.example.fourmemory.fusion;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;

@Repository
public class FusionDecisionRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public FusionDecisionRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void save(
            FusionDecisionDto decision,
            FusionInputDto input
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO fusion.decision (
                    id,
                    request_id,
                    status,
                    decision,
                    confidence,
                    conflict_mass,
                    hard_constraint,
                    fusion_policy_version,
                    trust_snapshot_ids,
                    combined_masses,
                    trace,
                    created_at
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?,
                    CAST(? AS jsonb),
                    CAST(? AS jsonb),
                    CAST(? AS jsonb),
                    ?
                )
                """,
                decision.decisionId(),
                decision.requestId(),
                decision.status().name(),
                decision.decision() == null
                        ? null
                        : decision.decision().name(),
                decision.confidence(),
                decision.conflictMass(),
                decision.hardConstraintTriggered(),
                decision.fusionPolicyVersion(),
                json(input.trustSnapshotIds()),
                json(decision.combinedMasses()),
                json(decision.trace()),
                Timestamp.from(decision.createdAt())
        );
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to serialize fusion decision",
                    exception
            );
        }
    }
}