package com.example.fourmemory.orchestration;

import com.example.fourmemory.api.EvaluationResponseDto;
import com.example.fourmemory.contract.EvaluationContextDto;
import com.example.fourmemory.contract.MemoryEnvelope;
import com.example.fourmemory.episodic.EpisodicResultDto;
import com.example.fourmemory.fusion.FusionDecisionDto;
import com.example.fourmemory.fusion.FusionInputDto;
import com.example.fourmemory.procedural.ProceduralResultDto;
import com.example.fourmemory.semantic.SemanticResultDto;
import com.example.fourmemory.statistical.StatisticalResultDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class EvaluationBundleRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ObjectMapper objectMapper;

    public EvaluationBundleRepository(
            JdbcTemplate jdbcTemplate,
            ObjectMapper objectMapper
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.objectMapper = objectMapper;
    }

    public void start(EvaluationContextDto context) {
        jdbcTemplate.update(
                """
                INSERT INTO fusion.evaluation_bundle (
                    request_id,
                    correlation_id,
                    evaluation_context,
                    status
                )
                VALUES (
                    ?, ?, CAST(? AS jsonb), 'RUNNING'
                )
                ON CONFLICT (request_id) DO NOTHING
                """,
                context.requestId(),
                context.correlationId(),
                json(context)
        );
    }

    public void complete(
            EvaluationContextDto context,
            MemoryEnvelope<SemanticResultDto> semantic,
            MemoryEnvelope<EpisodicResultDto> episodic,
            MemoryEnvelope<StatisticalResultDto> statistical,
            MemoryEnvelope<ProceduralResultDto> procedural,
            FusionInputDto fusionInput,
            FusionDecisionDto decision,
            String explanation
    ) {
        jdbcTemplate.update(
                """
                UPDATE fusion.evaluation_bundle
                SET decision_id = ?,
                    semantic_result = CAST(? AS jsonb),
                    episodic_result = CAST(? AS jsonb),
                    statistical_result = CAST(? AS jsonb),
                    procedural_result = CAST(? AS jsonb),
                    fusion_input = CAST(? AS jsonb),
                    fusion_decision = CAST(? AS jsonb),
                    explanation = ?,
                    status = ?,
                    completed_at = now()
                WHERE request_id = ?
                """,
                decision.decisionId(),
                json(semantic),
                json(episodic),
                json(statistical),
                json(procedural),
                json(fusionInput),
                json(decision),
                explanation,
                decision.status().name(),
                context.requestId()
        );
    }

    public void fail(
            String requestId,
            String message
    ) {
        jdbcTemplate.update(
                """
                UPDATE fusion.evaluation_bundle
                SET status = 'FAILED',
                    error_message = ?,
                    completed_at = now()
                WHERE request_id = ?
                """,
                message,
                requestId
        );
    }

    public Optional<EvaluationResponseDto> findCompletedByRequestId(
            String requestId
    ) {
        List<EvaluationResponseDto> results =
                jdbcTemplate.query(
                        """
                        SELECT
                            semantic_result::text,
                            episodic_result::text,
                            statistical_result::text,
                            procedural_result::text,
                            fusion_decision::text,
                            explanation
                        FROM fusion.evaluation_bundle
                        WHERE request_id = ?
                          AND status IN (
                            'COMPLETED',
                            'HUMAN_REVIEW_REQUIRED',
                            'INSUFFICIENT_EVIDENCE'
                          )
                        """,
                        (resultSet, rowNumber) ->
                                new EvaluationResponseDto(
                                        read(
                                                resultSet.getString(1),
                                                semanticEnvelopeType()
                                        ),
                                        read(
                                                resultSet.getString(2),
                                                episodicEnvelopeType()
                                        ),
                                        read(
                                                resultSet.getString(3),
                                                statisticalEnvelopeType()
                                        ),
                                        read(
                                                resultSet.getString(4),
                                                proceduralEnvelopeType()
                                        ),
                                        read(
                                                resultSet.getString(5),
                                                FusionDecisionDto.class
                                        ),
                                        resultSet.getString(6)
                                ),
                        requestId
                );

        return results.stream().findFirst();
    }

    public StoredEvaluationBundle findByDecisionId(
            UUID decisionId
    ) {
        List<StoredEvaluationBundle> results =
                jdbcTemplate.query(
                        """
                        SELECT
                            evaluation_context::text,
                            semantic_result::text,
                            episodic_result::text,
                            statistical_result::text,
                            procedural_result::text,
                            fusion_input::text,
                            fusion_decision::text,
                            explanation
                        FROM fusion.evaluation_bundle
                        WHERE decision_id = ?
                        """,
                        (resultSet, rowNumber) -> {
                            EvaluationResponseDto response =
                                    new EvaluationResponseDto(
                                            read(
                                                    resultSet.getString(2),
                                                    semanticEnvelopeType()
                                            ),
                                            read(
                                                    resultSet.getString(3),
                                                    episodicEnvelopeType()
                                            ),
                                            read(
                                                    resultSet.getString(4),
                                                    statisticalEnvelopeType()
                                            ),
                                            read(
                                                    resultSet.getString(5),
                                                    proceduralEnvelopeType()
                                            ),
                                            read(
                                                    resultSet.getString(7),
                                                    FusionDecisionDto.class
                                            ),
                                            resultSet.getString(8)
                                    );

                            return new StoredEvaluationBundle(
                                    read(
                                            resultSet.getString(1),
                                            EvaluationContextDto.class
                                    ),
                                    read(
                                            resultSet.getString(6),
                                            FusionInputDto.class
                                    ),
                                    response
                            );
                        },
                        decisionId
                );

        return results.stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Decision not found: " + decisionId
                        )
                );
    }

    private com.fasterxml.jackson.databind.JavaType
    semanticEnvelopeType() {
        return objectMapper.getTypeFactory()
                .constructParametricType(
                        MemoryEnvelope.class,
                        SemanticResultDto.class
                );
    }

    private com.fasterxml.jackson.databind.JavaType
    episodicEnvelopeType() {
        return objectMapper.getTypeFactory()
                .constructParametricType(
                        MemoryEnvelope.class,
                        EpisodicResultDto.class
                );
    }

    private com.fasterxml.jackson.databind.JavaType
    statisticalEnvelopeType() {
        return objectMapper.getTypeFactory()
                .constructParametricType(
                        MemoryEnvelope.class,
                        StatisticalResultDto.class
                );
    }

    private com.fasterxml.jackson.databind.JavaType
    proceduralEnvelopeType() {
        return objectMapper.getTypeFactory()
                .constructParametricType(
                        MemoryEnvelope.class,
                        ProceduralResultDto.class
                );
    }

    private String json(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to serialize evaluation bundle",
                    exception
            );
        }
    }

    private <T> T read(
            String value,
            Class<T> type
    ) {
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to deserialize " + type.getSimpleName(),
                    exception
            );
        }
    }

    private <T> T read(
            String value,
            com.fasterxml.jackson.databind.JavaType type
    ) {
        try {
            return objectMapper.readValue(value, type);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to deserialize evaluation envelope",
                    exception
            );
        }
    }
}