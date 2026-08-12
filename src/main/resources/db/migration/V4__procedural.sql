CREATE TABLE procedural.rule_package (
                                         id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                         package_key             VARCHAR(150) NOT NULL UNIQUE,
                                         name                    VARCHAR(255) NOT NULL,
                                         owner_team              VARCHAR(150) NOT NULL,
                                         created_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE procedural.rule_package_version (
                                                 id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                                 rule_package_id         UUID NOT NULL
                                                     REFERENCES procedural.rule_package(id),
                                                 version                 VARCHAR(50) NOT NULL,
                                                 status                  VARCHAR(30) NOT NULL,
                                                 artifact_checksum       CHAR(64) NOT NULL,
                                                 effective_from          TIMESTAMPTZ NOT NULL,
                                                 effective_to            TIMESTAMPTZ,
                                                 created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                                 UNIQUE(rule_package_id, version),

                                                 CHECK (status IN (
                                                                   'DRAFT',
                                                                   'APPROVED',
                                                                   'ACTIVE',
                                                                   'RETIRED'
                                                     )),

                                                 CHECK (
                                                     effective_to IS NULL
                                                         OR effective_to > effective_from
                                                     )
);

CREATE TABLE procedural.rule_definition (
                                            id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                            package_version_id      UUID NOT NULL
                                                REFERENCES procedural.rule_package_version(id),
                                            rule_key                VARCHAR(200) NOT NULL,
                                            name                    VARCHAR(255) NOT NULL,
                                            representation          VARCHAR(20) NOT NULL,
                                            enforcement_mode        VARCHAR(20) NOT NULL,
                                            severity                VARCHAR(20) NOT NULL,
                                            source_reference        VARCHAR(500),
                                            created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                            UNIQUE(package_version_id, rule_key),

                                            CHECK (representation IN ('DMN', 'DRL')),

                                            CHECK (enforcement_mode IN (
                                                                        'HARD',
                                                                        'SOFT',
                                                                        'ADVISORY'
                                                )),

                                            CHECK (severity IN (
                                                                'INFO',
                                                                'WARNING',
                                                                'ERROR',
                                                                'CRITICAL'
                                                ))
);

CREATE TABLE procedural.heuristic_factor (
                                             id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                             package_version_id      UUID NOT NULL
                                                 REFERENCES procedural.rule_package_version(id),
                                             factor_key              VARCHAR(150) NOT NULL,
                                             weight                  NUMERIC(12,8) NOT NULL,
                                             uses_semantic           BOOLEAN NOT NULL DEFAULT FALSE,
                                             uses_episodic           BOOLEAN NOT NULL DEFAULT FALSE,
                                             enabled                 BOOLEAN NOT NULL DEFAULT TRUE,
                                             created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                             UNIQUE(package_version_id, factor_key),

                                             CHECK (weight BETWEEN 0 AND 1)
);

CREATE TABLE procedural.heuristic_threshold (
                                                id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                                package_version_id      UUID NOT NULL
                                                    REFERENCES procedural.rule_package_version(id),
                                                minimum_score           NUMERIC(12,8) NOT NULL,
                                                maximum_score           NUMERIC(12,8) NOT NULL,
                                                candidate_outcome       VARCHAR(50) NOT NULL,
                                                created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                                CHECK (minimum_score >= 0),
                                                CHECK (maximum_score <= 1),
                                                CHECK (minimum_score <= maximum_score)
);

CREATE TABLE procedural.evaluation (
                                       id                      UUID PRIMARY KEY,
                                       request_id              VARCHAR(150) NOT NULL UNIQUE,
                                       package_version_id      UUID NOT NULL
                                           REFERENCES procedural.rule_package_version(id),
                                       status                  VARCHAR(30) NOT NULL,
                                       candidate_outcome       VARCHAR(50),
                                       heuristic_score         NUMERIC(12,8),
                                       hard_constraint         BOOLEAN NOT NULL DEFAULT FALSE,
                                       input_snapshot_hash     CHAR(64) NOT NULL,
                                       result                  JSONB NOT NULL,
                                       started_at              TIMESTAMPTZ NOT NULL,
                                       completed_at            TIMESTAMPTZ NOT NULL
);