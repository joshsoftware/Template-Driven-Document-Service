-- Template Admin LLD v2 §2.2: split templates into draft_templates (review workflow)
-- and active_templates (published versions only), with admin users and maker / checker roles.

-- ---------------------------------------------------------------
-- Enum types
-- ---------------------------------------------------------------
-- Rejecting is an action, not a stage: a rejected draft goes back from IN_REVIEW to IN_PROGRESS with review_comment
CREATE TYPE draft_template_stage   AS ENUM ('IN_PROGRESS', 'IN_REVIEW', 'APPROVED', 'PUBLISHED');
CREATE TYPE draft_template_status  AS ENUM ('DRAFT', 'SAVED', 'ACTIVE');
CREATE TYPE verification_status    AS ENUM ('PASS', 'FAIL');
CREATE TYPE active_template_status AS ENUM ('ACTIVE', 'INACTIVE');
CREATE TYPE admin_user_status      AS ENUM ('ACTIVE', 'DISABLED');
CREATE TYPE admin_role             AS ENUM ('MAKER', 'CHECKER', 'USER_ADMIN');
-- ---------------------------------------------------------------
-- templates → active_templates
-- ---------------------------------------------------------------
-- Several versions of a template_id can be ACTIVE at once
DROP INDEX uq_templates_one_active;
ALTER TABLE templates RENAME TO active_templates;
ALTER TABLE active_templates RENAME CONSTRAINT pk_templates TO pk_active_templates;
ALTER TABLE active_templates RENAME CONSTRAINT uq_templates_template_id_version
                                            TO uq_active_templates_template_id_version;
ALTER TABLE active_templates RENAME COLUMN name        TO description;
ALTER TABLE active_templates ALTER  COLUMN description TYPE VARCHAR(500);
ALTER TABLE active_templates RENAME COLUMN disabled_at TO deactivated_at;
-- ---------------------------------------------------------------
-- admin_users / admin_user_roles (makers, checkers, user admins)
-- ---------------------------------------------------------------
CREATE TABLE admin_users (
    id            UUID              NOT NULL DEFAULT gen_random_uuid(),
    username      VARCHAR(100)      NOT NULL,
    display_name  VARCHAR(150)      NOT NULL,
    status        admin_user_status NOT NULL DEFAULT 'ACTIVE',
    created_by    VARCHAR(100)      NOT NULL,
    created_at    TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    updated_by    VARCHAR(100)      NOT NULL,
    updated_at    TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    disabled_at   TIMESTAMPTZ,
    lock_version  INTEGER           NOT NULL DEFAULT 0,
    CONSTRAINT pk_admin_users PRIMARY KEY (id),
    CONSTRAINT uq_admin_users_username UNIQUE (username),
    CONSTRAINT ck_admin_users_username
        CHECK (username ~ '^[A-Za-z0-9._@-]{1,100}$'),
    -- disabled_at is set exactly when the user is DISABLED
    CONSTRAINT ck_admin_users_disabled_at
        CHECK ((status = 'DISABLED') = (disabled_at IS NOT NULL))
);
CREATE TABLE admin_user_roles (
    user_id  UUID       NOT NULL,
    role     admin_role NOT NULL,
    CONSTRAINT pk_admin_user_roles PRIMARY KEY (user_id, role),
    CONSTRAINT fk_admin_user_roles_user_id
        FOREIGN KEY (user_id) REFERENCES admin_users (id) ON DELETE RESTRICT
);
-- Users are never deleted, and the username (stored in every *_by column) never changes
CREATE FUNCTION fn_admin_users_guard() RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'admin_users row % cannot be deleted; disable it instead', OLD.id;
    END IF;
    IF NEW.username IS DISTINCT FROM OLD.username THEN
        RAISE EXCEPTION 'admin_users row %: username is fixed', OLD.id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER trg_admin_users_guard
    BEFORE UPDATE OR DELETE ON admin_users
    FOR EACH ROW EXECUTE FUNCTION fn_admin_users_guard();
-- System user that owns V1 drafts without a usable author. No roles, never logs in.
INSERT INTO admin_users (username, display_name, status, created_by, updated_by, disabled_at)
VALUES ('migration', 'Migration (system)', 'DISABLED', 'migration', 'migration', NOW());
-- Authors of V1 drafts become DISABLED users with no roles; a USER_ADMIN enables them and grants roles
INSERT INTO admin_users (username, display_name, status, created_by, updated_by, disabled_at)
SELECT DISTINCT created_by, created_by, 'DISABLED'::admin_user_status, 'migration', 'migration', NOW()
FROM   active_templates
WHERE  status = 'DRAFT'
AND    created_by ~ '^[A-Za-z0-9._@-]{1,100}$'
AND    created_by <> 'migration';
-- ---------------------------------------------------------------
-- draft_templates
-- ---------------------------------------------------------------
CREATE TABLE draft_templates (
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
    CONSTRAINT fk_draft_templates_source_template_version_id
        FOREIGN KEY (source_template_version_id) REFERENCES active_templates (id) ON DELETE RESTRICT,
    -- every actor is a registered admin user
    CONSTRAINT fk_draft_templates_created_by
        FOREIGN KEY (created_by)   REFERENCES admin_users (username) ON DELETE RESTRICT,
    CONSTRAINT fk_draft_templates_updated_by
        FOREIGN KEY (updated_by)   REFERENCES admin_users (username) ON DELETE RESTRICT,
    CONSTRAINT fk_draft_templates_submitted_by
        FOREIGN KEY (submitted_by) REFERENCES admin_users (username) ON DELETE RESTRICT,
    CONSTRAINT fk_draft_templates_reviewed_by
        FOREIGN KEY (reviewed_by)  REFERENCES admin_users (username) ON DELETE RESTRICT,
    CONSTRAINT fk_draft_templates_published_by
        FOREIGN KEY (published_by) REFERENCES admin_users (username) ON DELETE RESTRICT,
    CONSTRAINT ck_draft_templates_template_id
        CHECK (template_id ~ '^[A-Za-z0-9]{1,64}$'),
    -- status follows stage
    CONSTRAINT ck_draft_templates_stage_status
        CHECK (   (stage IN ('IN_PROGRESS', 'IN_REVIEW') AND status = 'DRAFT')
               OR (stage = 'APPROVED'  AND status = 'SAVED')
               OR (stage = 'PUBLISHED' AND status = 'ACTIVE')),
    -- past the editable stage only when complete and verified
    CONSTRAINT ck_draft_templates_ready
        CHECK (stage = 'IN_PROGRESS'
               OR (description   IS NOT NULL
               AND template_html IS NOT NULL AND mapping_json IS NOT NULL AND contract_json IS NOT NULL
               AND template_html_verification_status = 'PASS'
               AND contract_json_verification_status = 'PASS'
               AND mapping_json_verification_status  = 'PASS')),
    -- maker-checker: the reviewer is never the creator
    CONSTRAINT ck_draft_templates_reviewer_not_creator
        CHECK (reviewed_by IS NULL OR reviewed_by <> created_by)
    -- a rejection (IN_REVIEW -> IN_PROGRESS) must carry a comment: enforced in fn_draft_templates_guard
);
-- At most one open (not yet published) draft per template_id
CREATE UNIQUE INDEX uq_draft_templates_one_open
    ON draft_templates (template_id) WHERE stage <> 'PUBLISHED';
CREATE INDEX idx_draft_templates_stage ON draft_templates (stage);
CREATE INDEX idx_draft_templates_source_template_version_id ON draft_templates (source_template_version_id);
CREATE INDEX idx_draft_templates_created_by ON draft_templates (created_by);
-- ---------------------------------------------------------------
-- Move V1 DRAFT rows into draft_templates (stage IN_PROGRESS)
-- Verification statuses start at FAIL; the first save or submit recomputes them.
-- An author that isn't a valid username (or NULL) becomes 'migration'.
-- ---------------------------------------------------------------
INSERT INTO draft_templates (template_id, description, template_html, mapping_json, contract_json,
                             stage, status, created_by, created_at, updated_by, updated_at)
SELECT template_id, description, template_html, mapping_json, contract_json,
       'IN_PROGRESS', 'DRAFT',
       author, created_at,
       author, NOW()
FROM  (SELECT t.*,
              CASE WHEN created_by ~ '^[A-Za-z0-9._@-]{1,100}$' THEN created_by ELSE 'migration' END AS author
       FROM   active_templates t
       WHERE  status = 'DRAFT') v1_drafts;
DELETE FROM active_templates WHERE status = 'DRAFT';
-- ---------------------------------------------------------------
-- active_templates: ACTIVE / INACTIVE, complete content, link to its draft
-- ---------------------------------------------------------------
ALTER TABLE active_templates ALTER COLUMN status DROP DEFAULT;
ALTER TABLE active_templates ALTER COLUMN status TYPE active_template_status
    USING (CASE status::text WHEN 'ACTIVE' THEN 'ACTIVE' ELSE 'INACTIVE' END)::active_template_status;
ALTER TABLE active_templates ALTER COLUMN status SET DEFAULT 'ACTIVE';
DROP TYPE template_status;
ALTER TABLE active_templates ALTER COLUMN template_html SET NOT NULL;
ALTER TABLE active_templates ALTER COLUMN mapping_json  SET NOT NULL;
ALTER TABLE active_templates ALTER COLUMN contract_json SET NOT NULL;
ALTER TABLE active_templates ADD COLUMN draft_id UUID;
ALTER TABLE active_templates ADD CONSTRAINT fk_active_templates_draft_id
    FOREIGN KEY (draft_id) REFERENCES draft_templates (id) ON DELETE RESTRICT;
ALTER TABLE active_templates ADD CONSTRAINT uq_active_templates_draft_id UNIQUE (draft_id);
ALTER TABLE active_templates ADD CONSTRAINT ck_active_templates_template_id
    CHECK (template_id ~ '^[A-Za-z0-9]{1,64}$');
-- ---------------------------------------------------------------
-- active_templates is write-once: only status and its timestamps change
-- ---------------------------------------------------------------
ALTER TRIGGER trg_templates_write_once ON active_templates RENAME TO trg_active_templates_write_once;
CREATE OR REPLACE FUNCTION fn_templates_write_once() RETURNS TRIGGER AS $$
BEGIN
    IF NEW.template_id   IS DISTINCT FROM OLD.template_id
    OR NEW.version       IS DISTINCT FROM OLD.version
    OR NEW.description   IS DISTINCT FROM OLD.description
    OR NEW.template_html IS DISTINCT FROM OLD.template_html
    OR NEW.contract_json IS DISTINCT FROM OLD.contract_json
    OR NEW.mapping_json  IS DISTINCT FROM OLD.mapping_json
    OR NEW.draft_id      IS DISTINCT FROM OLD.draft_id THEN
        RAISE EXCEPTION 'active_templates row % is write-once', OLD.id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
-- ---------------------------------------------------------------
-- draft_templates: allowed stage moves only; a rejection carries a comment; content changes only in IN_PROGRESS;
-- template_id, created_by and source never change; PUBLISHED is final
-- ---------------------------------------------------------------
CREATE FUNCTION fn_draft_templates_guard() RETURNS TRIGGER AS $$
BEGIN
    IF OLD.stage = 'PUBLISHED' THEN
        RAISE EXCEPTION 'draft_templates row % is published and cannot change', OLD.id;
    END IF;
    IF NEW.template_id                IS DISTINCT FROM OLD.template_id
    OR NEW.created_by                 IS DISTINCT FROM OLD.created_by
    OR NEW.source_template_version_id IS DISTINCT FROM OLD.source_template_version_id THEN
        RAISE EXCEPTION 'draft_templates row %: template_id, created_by and source are fixed', OLD.id;
    END IF;
    IF NEW.stage <> OLD.stage AND NOT (
           (OLD.stage = 'IN_PROGRESS' AND NEW.stage = 'IN_REVIEW')
        OR (OLD.stage = 'IN_REVIEW'   AND NEW.stage IN ('IN_PROGRESS', 'APPROVED'))
        OR (OLD.stage = 'APPROVED'    AND NEW.stage = 'PUBLISHED')) THEN
        RAISE EXCEPTION 'draft_templates row %: % -> % is not allowed', OLD.id, OLD.stage, NEW.stage;
    END IF;
    -- Reject: back to IN_PROGRESS, always with the checker's comments
    IF OLD.stage = 'IN_REVIEW' AND NEW.stage = 'IN_PROGRESS'
       AND (NEW.review_comment IS NULL OR btrim(NEW.review_comment) = '') THEN
        RAISE EXCEPTION 'draft_templates row %: a rejection needs a review_comment', OLD.id;
    END IF;
    IF OLD.stage <> 'IN_PROGRESS' AND (
           NEW.description                       IS DISTINCT FROM OLD.description
        OR NEW.template_html                     IS DISTINCT FROM OLD.template_html
        OR NEW.mapping_json                      IS DISTINCT FROM OLD.mapping_json
        OR NEW.contract_json                     IS DISTINCT FROM OLD.contract_json
        OR NEW.template_html_verification_status IS DISTINCT FROM OLD.template_html_verification_status
        OR NEW.contract_json_verification_status IS DISTINCT FROM OLD.contract_json_verification_status
        OR NEW.mapping_json_verification_status  IS DISTINCT FROM OLD.mapping_json_verification_status) THEN
        RAISE EXCEPTION 'draft_templates row % can only be edited in IN_PROGRESS', OLD.id;
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
CREATE TRIGGER trg_draft_templates_guard
    BEFORE UPDATE ON draft_templates
    FOR EACH ROW EXECUTE FUNCTION fn_draft_templates_guard();
