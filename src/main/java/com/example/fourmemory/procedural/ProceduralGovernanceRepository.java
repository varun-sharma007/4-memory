package com.example.fourmemory.procedural;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class ProceduralGovernanceRepository {

    private final JdbcTemplate jdbcTemplate;
    private final ProceduralProperties properties;

    public ProceduralGovernanceRepository(
            JdbcTemplate jdbcTemplate,
            ProceduralProperties properties
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.properties = properties;
    }

    public RulePackageSelection resolve(
            Instant evaluationTime
    ) {
        List<PackageRow> packages =
                jdbcTemplate.query(
                        """
                        SELECT
                            pv.id,
                            p.package_key,
                            pv.version,
                            pv.artifact_checksum
                        FROM procedural.rule_package_version pv
                        JOIN procedural.rule_package p
                          ON p.id = pv.rule_package_id
                        WHERE p.package_key = ?
                          AND pv.status = 'ACTIVE'
                          AND pv.effective_from <= ?
                          AND (
                            pv.effective_to IS NULL
                            OR pv.effective_to > ?
                          )
                        ORDER BY pv.effective_from DESC
                        LIMIT 1
                        """,
                        (resultSet, rowNumber) ->
                                mapPackage(resultSet),
                        properties.packageKey(),
                        Timestamp.from(evaluationTime),
                        Timestamp.from(evaluationTime)
                );

        if (packages.isEmpty()) {
            throw new IllegalStateException(
                    "No active rule package exists for "
                            + properties.packageKey()
            );
        }

        PackageRow selected = packages.get(0);

        List<Map.Entry<String, Double>> factorRows =
                jdbcTemplate.query(
                        """
                        SELECT factor_key, weight
                        FROM procedural.heuristic_factor
                        WHERE package_version_id = ?
                          AND enabled = TRUE
                        ORDER BY factor_key
                        """,
                        (resultSet, rowNumber) ->
                                Map.entry(
                                        resultSet.getString(
                                                "factor_key"
                                        ),
                                        resultSet.getDouble(
                                                "weight"
                                        )
                                ),
                        selected.id()
                );

        Map<String, Double> weights =
                new LinkedHashMap<>();

        factorRows.forEach(entry ->
                weights.put(
                        entry.getKey(),
                        entry.getValue()
                )
        );

        return new RulePackageSelection(
                selected.id(),
                selected.packageKey(),
                selected.version(),
                selected.checksum(),
                Map.copyOf(weights)
        );
    }

    public DecisionThreshold resolveThreshold(
            UUID packageVersionId,
            double score
    ) {
        List<DecisionThreshold> thresholds =
                jdbcTemplate.query(
                        """
                        SELECT
                            minimum_score,
                            maximum_score,
                            candidate_outcome
                        FROM procedural.heuristic_threshold
                        WHERE package_version_id = ?
                          AND ? >= minimum_score
                          AND ? <= maximum_score
                        ORDER BY minimum_score DESC
                        LIMIT 1
                        """,
                        (resultSet, rowNumber) ->
                                new DecisionThreshold(
                                        resultSet.getDouble(
                                                "minimum_score"
                                        ),
                                        resultSet.getDouble(
                                                "maximum_score"
                                        ),
                                        resultSet.getString(
                                                "candidate_outcome"
                                        )
                                ),
                        packageVersionId,
                        score,
                        score
                );

        if (thresholds.isEmpty()) {
            throw new IllegalStateException(
                    "No heuristic threshold exists for score "
                            + score
            );
        }

        return thresholds.get(0);
    }

    private PackageRow mapPackage(
            ResultSet resultSet
    ) {
        try {
            return new PackageRow(
                    resultSet.getObject("id", UUID.class),
                    resultSet.getString("package_key"),
                    resultSet.getString("version"),
                    resultSet.getString(
                            "artifact_checksum"
                    )
            );
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to map rule package",
                    exception
            );
        }
    }

    public record DecisionThreshold(
            double minimumScore,
            double maximumScore,
            String candidateOutcome
    ) {
    }

    private record PackageRow(
            UUID id,
            String packageKey,
            String version,
            String checksum
    ) {
    }
}