-- Who last activated / deactivated each published version, next to activated_at / deactivated_at.
-- Both are admin usernames, like draft_templates.published_by. Not covered by trg_active_templates_write_once:
-- like status and its timestamps, they change after publish.
ALTER TABLE active_templates ADD COLUMN activated_by   VARCHAR(100);
ALTER TABLE active_templates ADD COLUMN deactivated_by VARCHAR(100);
ALTER TABLE active_templates ADD CONSTRAINT fk_active_templates_activated_by
    FOREIGN KEY (activated_by)   REFERENCES admin_users (username) ON DELETE RESTRICT;
ALTER TABLE active_templates ADD CONSTRAINT fk_active_templates_deactivated_by
    FOREIGN KEY (deactivated_by) REFERENCES admin_users (username) ON DELETE RESTRICT;

-- Publish activates a version at the moment it creates it, so where activated_at still equals created_at the
-- publisher (created_by) activated it. Any other activation or deactivation has no recorded actor: left NULL.
UPDATE active_templates t
SET    activated_by = t.created_by
WHERE  t.activated_at = t.created_at
AND    EXISTS (SELECT 1 FROM admin_users u WHERE u.username = t.created_by);
