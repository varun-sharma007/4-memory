CREATE TABLE fusion.decision (
                                 id                      UUID PRIMARY KEY,
                                 request_id              VARCHAR(150) NOT NULL UNIQUE,
                                 status                  VARCHAR(40) NOT NULL,
                                 decision                VARCHAR(50),
                                 confidence              NUMERIC(12,8),
                                 conflict_mass           NUMERIC(12,8),
                                 hard_constraint         BOOLEAN NOT NULL DEFAULT FALSE,
                                 fusion_policy_version   VARCHAR(50) NOT NULL,
                                 trust_snapshot_ids      JSONB NOT NULL,
                                 combined_masses         JSONB NOT NULL DEFAULT '{}'::jsonb,
                                 trace                   JSONB NOT NULL,
                                 created_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE fusion.human_review (
                                     id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                     decision_id             UUID NOT NULL REFERENCES fusion.decision(id),
                                     system_decision         VARCHAR(50),
                                     reviewed_decision       VARCHAR(50) NOT NULL,
                                     accepted                BOOLEAN NOT NULL,
                                     reviewer                VARCHAR(150) NOT NULL,
                                     reason                  TEXT NOT NULL,
                                     reviewed_at             TIMESTAMPTZ NOT NULL DEFAULT now(),

                                     UNIQUE(decision_id)
);

CREATE TABLE governance.change_proposal (
                                            id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                            decision_id             UUID NOT NULL REFERENCES fusion.decision(id),
                                            proposal_type           VARCHAR(40) NOT NULL,
                                            target_component        VARCHAR(30) NOT NULL,
                                            description             TEXT NOT NULL,
                                            evidence                JSONB NOT NULL,
                                            status                  VARCHAR(30) NOT NULL DEFAULT 'OPEN',
                                            created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),

                                            CHECK (proposal_type IN (
                                                                     'FACT_CORRECTION',
                                                                     'ONTOLOGY_CHANGE',
                                                                     'RULE_GAP',
                                                                     'RULE_FALSE_POSITIVE',
                                                                     'RULE_FALSE_NEGATIVE',
                                                                     'HEURISTIC_REVIEW'
                                                )),

                                            CHECK (target_component IN (
                                                                        'SEMANTIC',
                                                                        'PROCEDURAL'
                                                )),

                                            CHECK (status IN (
                                                              'OPEN',
                                                              'IN_REVIEW',
                                                              'APPROVED',
                                                              'REJECTED',
                                                              'IMPLEMENTED'
                                                ))
);

CREATE TABLE integration.outbox_event (
                                          id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                          aggregate_type          VARCHAR(100) NOT NULL,
                                          aggregate_id            UUID NOT NULL,
                                          event_type              VARCHAR(150) NOT NULL,
                                          payload                 JSONB NOT NULL,
                                          status                  VARCHAR(20) NOT NULL DEFAULT 'PENDING',
                                          retry_count             INTEGER NOT NULL DEFAULT 0,
                                          created_at              TIMESTAMPTZ NOT NULL DEFAULT now(),
                                          published_at            TIMESTAMPTZ,

                                          CHECK (status IN (
                                                            'PENDING',
                                                            'PUBLISHED',
                                                            'FAILED'
                                              ))
);