package com.example.fourmemory.episodic;

import com.example.fourmemory.contract.DecisionOutcome;
import com.example.fourmemory.contract.EvaluationContextDto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class EpisodicRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;
    private final PgVectorFormatter vectorFormatter;

    public EpisodicRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper,
            PgVectorFormatter vectorFormatter
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
        this.vectorFormatter = vectorFormatter;
    }

    public List<SimilarEpisodeDto> findSimilar(
            EvaluationContextDto context,
            float[] queryEmbedding,
            int topK
    ) {
        String vector =
                vectorFormatter.format(queryEmbedding);

        return jdbcTemplate.query(
                """
                SELECT
                    id,
                    claim_id,
                    reviewed_decision,
                    context,
                    1 - (
                        embedding <=> CAST(? AS vector)
                    ) AS similarity
                FROM episodic.episode
                WHERE tenant = ?
                  AND jurisdiction = ?
                  AND product_code = ?
                  AND claim_type = ?
                ORDER BY
                    embedding <=> CAST(? AS vector)
                LIMIT ?
                """,
                (resultSet, rowNumber) ->
                        mapSimilarEpisode(resultSet),
                vector,
                context.tenant(),
                context.jurisdiction(),
                context.productCode(),
                context.claimType(),
                vector,
                topK
        );
    }

    public void save(
            ReviewedEpisodeCommand command
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO episodic.episode (
                    id,
                    claim_id,
                    tenant,
                    jurisdiction,
                    product_code,
                    claim_type,
                    description,
                    system_decision,
                    reviewed_decision,
                    reviewer,
                    review_reason,
                    context,
                    evidence,
                    component_versions,
                    embedding_model,
                    embedding,
                    reviewed_at
                )
                VALUES (
                    ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?,
                    CAST(? AS jsonb),
                    CAST(? AS jsonb),
                    CAST(? AS jsonb),
                    ?,
                    CAST(? AS vector),
                    ?
                )
                """,
                command.episodeId(),
                command.context().claimId(),
                command.context().tenant(),
                command.context().jurisdiction(),
                command.context().productCode(),
                command.context().claimType(),
                command.context().description(),
                command.systemDecision() == null
                        ? null
                        : command.systemDecision().name(),
                command.reviewedDecision().name(),
                command.reviewer(),
                command.reviewReason(),
                json(command.context()),
                json(command.evidence()),
                json(command.componentVersions()),
                command.embeddingModel(),
                vectorFormatter.format(
                        command.embedding()
                ),
                Timestamp.from(command.reviewedAt())
        );
    }

    public int count() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM episodic.episode",
                Integer.class
        );

        return count == null ? 0 : count;
    }

    private SimilarEpisodeDto mapSimilarEpisode(
            ResultSet resultSet
    ) {
        try {
            return new SimilarEpisodeDto(
                    resultSet.getObject(
                            "id",
                            UUID.class
                    ),
                    resultSet.getString("claim_id"),
                    resultSet.getString(
                            "reviewed_decision"
                    ),
                    resultSet.getDouble("similarity"),
                    objectMapper.readValue(
                            resultSet.getString("context"),
                            new TypeReference<
                                    LinkedHashMap<String, Object>
                                    >() {
                            }
                    )
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to map similar episode",
                    exception
            );
        }
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to serialize episodic data",
                    exception
            );
        }
    }
}