-- Mapping builder inputs; draft only, active_templates is unchanged
-- Idempotent: creates draft_templates (shape from V2__draft_and_active_templates) only when missing.
-- FKs to admin_users / active_templates and the guard trigger are left to that migration.

-- ---------------------------------------------------------------
-- Enum types used by draft_templates
-- ---------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'draft_template_stage') THEN
        CREATE TYPE draft_template_stage AS ENUM ('IN_PROGRESS', 'IN_REVIEW', 'REJECTED', 'APPROVED', 'PUBLISHED');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'draft_template_status') THEN
        CREATE TYPE draft_template_status AS ENUM ('DRAFT', 'SAVED', 'ACTIVE');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_type WHERE typname = 'verification_status') THEN
        CREATE TYPE verification_status AS ENUM ('PASS', 'FAIL');
    END IF;
END
$$;

-- ---------------------------------------------------------------
-- draft_templates
-- ---------------------------------------------------------------
CREATE TABLE IF NOT EXISTS draft_templates (
    id                                UUID                  NOT NULL DEFAULT gen_random_uuid(),
    template_id                       VARCHAR(64)           NOT NULL,
    description                       VARCHAR(500),
    template_html                     TEXT,
    mapping_json                      TEXT,
    contract_json                     TEXT,
    template_html_verification_status verification_status   NOT NULL DEFAULT 'FAIL',
    contract_json_verification_status verification_status   NOT NULL DEFAULT 'FAIL',
    mapping_json_verification_status  verification_status   NOT NULL DEFAULT 'FAIL',
    stage                             draft_template_stage  NOT NULL DEFAULT 'IN_PROGRESS',
    status                            draft_template_status NOT NULL DEFAULT 'DRAFT',
    source_template_version_id        UUID,
    review_comment                    VARCHAR(2000),
    created_by                        VARCHAR(100)          NOT NULL,
    created_at                        TIMESTAMPTZ           NOT NULL DEFAULT NOW(),
    updated_by                        VARCHAR(100)          NOT NULL,
    updated_at                        TIMESTAMPTZ           NOT NULL DEFAULT NOW(),
    submitted_by                      VARCHAR(100),
    submitted_at                      TIMESTAMPTZ,
    reviewed_by                       VARCHAR(100),
    reviewed_at                       TIMESTAMPTZ,
    published_by                      VARCHAR(100),
    published_at                      TIMESTAMPTZ,
    lock_version                      INTEGER               NOT NULL DEFAULT 0,
    CONSTRAINT pk_draft_templates PRIMARY KEY (id),
    CONSTRAINT ck_draft_templates_template_id
        CHECK (template_id ~ '^[A-Za-z0-9]{1,64}$'),
    -- status follows stage
    CONSTRAINT ck_draft_templates_stage_status
        CHECK (   (stage IN ('IN_PROGRESS', 'IN_REVIEW', 'REJECTED') AND status = 'DRAFT')
               OR (stage = 'APPROVED'  AND status = 'SAVED')
               OR (stage = 'PUBLISHED' AND status = 'ACTIVE')),
    -- past the editable stages only when complete and verified
    CONSTRAINT ck_draft_templates_ready
        CHECK (stage IN ('IN_PROGRESS', 'REJECTED')
               OR (description   IS NOT NULL
               AND template_html IS NOT NULL AND mapping_json IS NOT NULL AND contract_json IS NOT NULL
               AND template_html_verification_status = 'PASS'
               AND contract_json_verification_status = 'PASS'
               AND mapping_json_verification_status  = 'PASS')),
    -- maker-checker: the reviewer is never the creator
    CONSTRAINT ck_draft_templates_reviewer_not_creator
        CHECK (reviewed_by IS NULL OR reviewed_by <> created_by),
    -- a rejection always carries comments
    CONSTRAINT ck_draft_templates_reject_comment
        CHECK (stage <> 'REJECTED' OR review_comment IS NOT NULL)
);

-- At most one open (not yet published) draft per template_id
CREATE UNIQUE INDEX IF NOT EXISTS uq_draft_templates_one_open
    ON draft_templates (template_id) WHERE stage <> 'PUBLISHED';
CREATE INDEX IF NOT EXISTS idx_draft_templates_stage ON draft_templates (stage);
CREATE INDEX IF NOT EXISTS idx_draft_templates_source_template_version_id ON draft_templates (source_template_version_id);
CREATE INDEX IF NOT EXISTS idx_draft_templates_created_by ON draft_templates (created_by);

-- ---------------------------------------------------------------
-- Builder input columns
-- ---------------------------------------------------------------
ALTER TABLE draft_templates
    ADD COLUMN IF NOT EXISTS template_fields_json TEXT,
    ADD COLUMN IF NOT EXISTS sample_payload       TEXT,
    ADD COLUMN IF NOT EXISTS raw_mapping_json     TEXT,
    ADD COLUMN IF NOT EXISTS template_metadata    TEXT;
