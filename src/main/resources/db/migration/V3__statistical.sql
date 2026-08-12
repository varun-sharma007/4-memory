CREATE TABLE statistical.trust_observation (
                                               id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                               feedback_id             UUID NOT NULL,
                                               decision_id             UUID NOT NULL,
                                               memory_type             VARCHAR(30) NOT NULL,
                                               requested_scope         VARCHAR(500) NOT NULL,
                                               selected_scope          VARCHAR(500) NOT NULL,
                                               alignment               VARCHAR(30) NOT NULL,
                                               alpha_increment         NUMERIC(12,6) NOT NULL DEFAULT 0,
                                               beta_increment          NUMERIC(12,6) NOT NULL DEFAULT 0,
                                               dependent               BOOLEAN NOT NULL DEFAULT FALSE,
                                               reason                  TEXT NOT NULL,
                                               created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                               UNIQUE(feedback_id, memory_type),

                                               CHECK (memory_type IN (
                                                                      'SEMANTIC',
                                                                      'EPISODIC',
                                                                      'PROCEDURAL'
                                                   )),

                                               CHECK (alignment IN (
                                                                    'ALIGNED',
                                                                    'PARTIALLY_ALIGNED',
                                                                    'NOT_ALIGNED',
                                                                    'ABSTAINED',
                                                                    'NOT_APPLICABLE'
                                                   ))
);

CREATE TABLE statistical.trust_snapshot (
                                            id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                            memory_type             VARCHAR(30) NOT NULL,
                                            scope_key               VARCHAR(500) NOT NULL,
                                            alpha                   NUMERIC(12,6) NOT NULL,
                                            beta                    NUMERIC(12,6) NOT NULL,
                                            weight                  NUMERIC(12,8) NOT NULL,
                                            effective_sample_size   NUMERIC(12,6) NOT NULL,
                                            method                  VARCHAR(100) NOT NULL,
                                            method_version          VARCHAR(50) NOT NULL,
                                            previous_snapshot_id    UUID REFERENCES statistical.trust_snapshot(id),
                                            reason                  TEXT NOT NULL,
                                            created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                            CHECK (memory_type IN (
                                                                   'SEMANTIC',
                                                                   'EPISODIC',
                                                                   'PROCEDURAL'
                                                )),

                                            CHECK (alpha > 0),
                                            CHECK (beta > 0),
                                            CHECK (weight BETWEEN 0 AND 1)
);

CREATE INDEX trust_snapshot_lookup_idx
    ON statistical.trust_snapshot (
                                   memory_type,
                                   scope_key,
                                   created_at DESC
        );