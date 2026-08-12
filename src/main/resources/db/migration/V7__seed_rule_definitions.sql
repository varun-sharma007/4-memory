INSERT INTO procedural.rule_definition (
    package_version_id,
    rule_key,
    name,
    representation,
    enforcement_mode,
    severity,
    source_reference
)
SELECT
    id,
    'CLAIM_ELIGIBILITY',
    'Claim eligibility decision',
    'DMN',
    'HARD',
    'CRITICAL',
    'POLICY-CLAUSE-ELIGIBILITY'
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.rule_definition (
    package_version_id,
    rule_key,
    name,
    representation,
    enforcement_mode,
    severity,
    source_reference
)
SELECT
    id,
    'HIGH_VALUE_CLASSIFICATION',
    'High-value claim classification',
    'DRL',
    'SOFT',
    'WARNING',
    'GOVERNANCE-HIGH-VALUE'
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.rule_definition (
    package_version_id,
    rule_key,
    name,
    representation,
    enforcement_mode,
    severity,
    source_reference
)
SELECT
    id,
    'INCOMPLETE_EVIDENCE',
    'Incomplete evidence classification',
    'DRL',
    'SOFT',
    'WARNING',
    'GOVERNANCE-DOCUMENTS'
FROM procedural.rule_package_version
WHERE version = '1.0.0';

INSERT INTO procedural.rule_definition (
    package_version_id,
    rule_key,
    name,
    representation,
    enforcement_mode,
    severity,
    source_reference
)
SELECT
    id,
    'EPISODIC_ESCALATION',
    'Similar-case escalation heuristic',
    'DRL',
    'ADVISORY',
    'WARNING',
    'GOVERNANCE-EPISODIC'
FROM procedural.rule_package_version
WHERE version = '1.0.0';