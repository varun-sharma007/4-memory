package com.example.fourmemory.statistical;

import com.example.fourmemory.contract.MemoryType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class StatisticalRepository {

    private final JdbcTemplate jdbcTemplate;

    public StatisticalRepository(
            JdbcTemplate jdbcTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public TrustSnapshot findLatest(
            MemoryType memoryType,
            String scopeKey
    ) {
        List<TrustSnapshot> snapshots =
                jdbcTemplate.query(
                        """
                        SELECT
                            id,
                            memory_type,
                            scope_key,
                            alpha,
                            beta,
                            weight,
                            effective_sample_size,
                            method,
                            method_version,
                            previous_snapshot_id,
                            reason,
                            created_at
                        FROM statistical.trust_snapshot
                        WHERE memory_type = ?
                          AND scope_key = ?
                        ORDER BY created_at DESC
                        LIMIT 1
                        """,
                        (resultSet, rowNumber) ->
                                mapSnapshot(resultSet),
                        memoryType.name(),
                        scopeKey
                );

        return snapshots.isEmpty()
                ? null
                : snapshots.get(0);
    }

    public void saveObservation(
            TrustObservationCommand command,
            String selectedScope,
            double alphaIncrement,
            double betaIncrement
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO statistical.trust_observation (
                    feedback_id,
                    decision_id,
                    memory_type,
                    requested_scope,
                    selected_scope,
                    alignment,
                    alpha_increment,
                    beta_increment,
                    dependent,
                    reason
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                command.feedbackId(),
                command.decisionId(),
                command.memoryType().name(),
                command.requestedScope(),
                selectedScope,
                command.alignment().name(),
                alphaIncrement,
                betaIncrement,
                command.dependent(),
                command.reason()
        );
    }

    public TrustSnapshot saveSnapshot(
            MemoryType memoryType,
            String scopeKey,
            double alpha,
            double beta,
            String method,
            String methodVersion,
            UUID previousSnapshotId,
            String reason
    ) {
        UUID id = UUID.randomUUID();
        double weight = alpha / (alpha + beta);
        double sampleSize = alpha + beta;
        Instant createdAt = Instant.now();

        jdbcTemplate.update(
                """
                INSERT INTO statistical.trust_snapshot (
                    id,
                    memory_type,
                    scope_key,
                    alpha,
                    beta,
                    weight,
                    effective_sample_size,
                    method,
                    method_version,
                    previous_snapshot_id,
                    reason,
                    created_at
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                id,
                memoryType.name(),
                scopeKey,
                alpha,
                beta,
                weight,
                sampleSize,
                method,
                methodVersion,
                previousSnapshotId,
                reason,
                Timestamp.from(createdAt)
        );

        return new TrustSnapshot(
                id,
                memoryType,
                scopeKey,
                alpha,
                beta,
                weight,
                sampleSize,
                method,
                methodVersion,
                previousSnapshotId,
                reason,
                createdAt
        );
    }

    private TrustSnapshot mapSnapshot(
            ResultSet resultSet
    ) {
        try {
            return new TrustSnapshot(
                    resultSet.getObject(
                            "id",
                            UUID.class
                    ),
                    MemoryType.valueOf(
                            resultSet.getString(
                                    "memory_type"
                            )
                    ),
                    resultSet.getString("scope_key"),
                    resultSet.getDouble("alpha"),
                    resultSet.getDouble("beta"),
                    resultSet.getDouble("weight"),
                    resultSet.getDouble(
                            "effective_sample_size"
                    ),
                    resultSet.getString("method"),
                    resultSet.getString(
                            "method_version"
                    ),
                    resultSet.getObject(
                            "previous_snapshot_id",
                            UUID.class
                    ),
                    resultSet.getString("reason"),
                    resultSet.getTimestamp("created_at")
                            .toInstant()
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to map trust snapshot",
                    exception
            );
        }
    }
}