INSERT INTO statistical.trust_snapshot (
    memory_type,
    scope_key,
    alpha,
    beta,
    weight,
    effective_sample_size,
    method,
    method_version,
    reason
)
VALUES
    (
        'SEMANTIC',
        'GLOBAL',
        8,
        2,
        0.8,
        10,
        'BETA_REPUTATION',
        '1.0',
        'Approved cold-start prior'
    ),
    (
        'EPISODIC',
        'GLOBAL',
        6,
        4,
        0.6,
        10,
        'BETA_REPUTATION',
        '1.0',
        'Approved cold-start prior'
    ),
    (
        'PROCEDURAL',
        'GLOBAL',
        8,
        2,
        0.8,
        10,
        'BETA_REPUTATION',
        '1.0',
        'Approved cold-start prior'
    );

INSERT INTO procedural.rule_package (
    package_key,
    name,
    owner_team
)
VALUES (
           'health-claims',
           'Health Claim Procedural Rules',
           'Claims Architecture'
       );

INSERT INTO procedural.rule_package_version (
    rule_package_id,
    version,
    status,
    artifact_checksum,
    effective_from
)
SELECT
    id,
    '1.0.0',
    'ACTIVE',
    repeat('0', 64),
    TIMESTAMPTZ '2026-01-01 00:00:00+00'
FROM procedural.rule_package
WHERE package_key = 'health-claims';

INSERT INTO procedural.heuristic_factor (
    package_version_id,
    factor_key,
    weight,
    uses_semantic,
    uses_episodic
)
SELECT id, 'HIGH_VALUE', 0.30, FALSE, FALSE
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.heuristic_factor (
    package_version_id,
    factor_key,
    weight,
    uses_semantic,
    uses_episodic
)
SELECT id, 'INCOMPLETE_EVIDENCE', 0.30, FALSE, FALSE
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.heuristic_factor (
    package_version_id,
    factor_key,
    weight,
    uses_semantic,
    uses_episodic
)
SELECT id, 'EPISODIC_ESCALATION', 0.40, FALSE, TRUE
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.heuristic_threshold (
    package_version_id,
    minimum_score,
    maximum_score,
    candidate_outcome
)
SELECT id, 0.00, 0.29999999, 'APPROVE'
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.heuristic_threshold (
    package_version_id,
    minimum_score,
    maximum_score,
    candidate_outcome
)
SELECT id, 0.30, 0.59999999, 'NEED_MORE_INFORMATION'
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.heuristic_threshold (
    package_version_id,
    minimum_score,
    maximum_score,
    candidate_outcome
)
SELECT id, 0.60, 1.00, 'MANUAL_REVIEW'
FROM procedural.rule_package_version
WHERE version = '1.0.0';