CREATE TABLE episodic.episode (
                                  id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                  claim_id                VARCHAR(100) NOT NULL,
                                  tenant                  VARCHAR(100) NOT NULL,
                                  jurisdiction            VARCHAR(50) NOT NULL,
                                  product_code            VARCHAR(100) NOT NULL,
                                  claim_type              VARCHAR(100) NOT NULL,
                                  description             TEXT NOT NULL,
                                  system_decision         VARCHAR(50),
                                  reviewed_decision       VARCHAR(50) NOT NULL,
                                  reviewer                VARCHAR(150) NOT NULL,
                                  review_reason           TEXT NOT NULL,
                                  context                 JSONB NOT NULL,
                                  evidence                JSONB NOT NULL DEFAULT '[]'::jsonb,
                                  component_versions      JSONB NOT NULL DEFAULT '{}'::jsonb,
                                  embedding_model         VARCHAR(200) NOT NULL,
                                  embedding               vector(768) NOT NULL,
                                  reviewed_at             TIMESTAMPTZ NOT NULL,
                                  created_at              TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX episode_scope_idx
    ON episodic.episode (
                         tenant,
                         jurisdiction,
                         product_code,
                         claim_type,
                         reviewed_at DESC
        );

CREATE INDEX episode_embedding_hnsw_idx
    ON episodic.episode
    USING hnsw (embedding vector_cosine_ops);