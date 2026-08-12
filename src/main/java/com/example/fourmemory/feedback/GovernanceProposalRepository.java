package com.example.fourmemory.feedback;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.UUID;

@Repository
public class GovernanceProposalRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public GovernanceProposalRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public UUID semanticProposal(
            UUID decisionId,
            String description,
            Map<String, Object> evidence
    ) {
        return save(
                decisionId,
                "FACT_CORRECTION",
                "SEMANTIC",
                description,
                evidence
        );
    }

    public UUID proceduralProposal(
            UUID decisionId,
            String proposalType,
            String description,
            Map<String, Object> evidence
    ) {
        return save(
                decisionId,
                proposalType,
                "PROCEDURAL",
                description,
                evidence
        );
    }

    private UUID save(
            UUID decisionId,
            String proposalType,
            String target,
            String description,
            Map<String, Object> evidence
    ) {
        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO governance.change_proposal (
                    id,
                    decision_id,
                    proposal_type,
                    target_component,
                    description,
                    evidence
                )
                VALUES (
                    ?, ?, ?, ?, ?, CAST(? AS jsonb)
                )
                """,
                id,
                decisionId,
                proposalType,
                target,
                description,
                json(evidence)
        );

        return id;
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}