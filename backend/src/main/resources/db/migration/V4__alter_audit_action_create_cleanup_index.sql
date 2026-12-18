-- Document cleanup: the CLEANUP audit action, written when the cleanup sweep deletes the PDF of an EXPIRED or
-- FAILED job, and an index holding only jobs whose PDF still waits for cleanup.

ALTER TYPE audit_action ADD VALUE 'CLEANUP';

-- A job leaves this index once cleanup clears its storage_path, so it stays small as document_jobs grows
CREATE INDEX idx_document_jobs_cleanup ON document_jobs (completed_at)
    WHERE storage_path IS NOT NULL AND status IN ('EXPIRED', 'FAILED');
