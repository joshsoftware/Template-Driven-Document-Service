-- A template_id may have several open drafts at once. Each one publishes as its own version, and several
-- versions of a template_id can be ACTIVE together, so different services can use different versions.
DROP INDEX IF EXISTS uq_draft_templates_one_open;
CREATE INDEX IF NOT EXISTS idx_draft_templates_template_id ON draft_templates (template_id);
