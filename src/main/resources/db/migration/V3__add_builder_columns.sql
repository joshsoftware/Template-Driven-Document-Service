-- Mapping builder inputs; draft only, active_templates is unchanged
ALTER TABLE draft_templates
    ADD COLUMN IF NOT EXISTS template_fields_json TEXT,
    ADD COLUMN IF NOT EXISTS sample_payload       TEXT,
    ADD COLUMN IF NOT EXISTS raw_mapping_json     TEXT,
    ADD COLUMN IF NOT EXISTS template_metadata    TEXT;
