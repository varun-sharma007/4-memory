CREATE TABLE fusion.evaluation_bundle (
                                          id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                          request_id              VARCHAR(150) NOT NULL UNIQUE,
                                          correlation_id          VARCHAR(150) NOT NULL,
                                          decision_id             UUID UNIQUE
                                              REFERENCES fusion.decision(id),
                                          evaluation_context      JSONB NOT NULL,
                                          semantic_result         JSONB,
                                          episodic_result         JSONB,
                                          statistical_result      JSONB,
                                          procedural_result       JSONB,
                                          fusion_input            JSONB,
                                          fusion_decision         JSONB,
                                          explanation             TEXT,
                                          status                  VARCHAR(40) NOT NULL,
                                          error_message           TEXT,
                                          created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
                                          completed_at            TIMESTAMPTZ,

                                          CHECK (status IN (
                                                            'RUNNING',
                                                            'COMPLETED',
                                                            'HUMAN_REVIEW_REQUIRED',
                                                            'INSUFFICIENT_EVIDENCE',
                                                            'FAILED'
                                              ))
);

CREATE INDEX evaluation_bundle_decision_idx
    ON fusion.evaluation_bundle(decision_id);

CREATE INDEX evaluation_bundle_claim_idx
    ON fusion.evaluation_bundle(
        ((evaluation_context ->> 'claimId'))
    );

CREATE TABLE integration.feedback_event (
                                            id                      UUID PRIMARY KEY,
                                            decision_id             UUID NOT NULL
                                                REFERENCES fusion.decision(id),
                                            request_id              VARCHAR(150) NOT NULL,
                                            payload                 JSONB NOT NULL,
                                            status                  VARCHAR(30) NOT NULL,
                                            created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                            UNIQUE(decision_id),

                                            CHECK (status IN (
                                                              'RECEIVED',
                                                              'PROCESSED',
                                                              'PARTIAL',
                                                              'FAILED'
                                                ))
);