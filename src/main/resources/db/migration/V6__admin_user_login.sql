-- Admin login with email and password (replaces the trusted X-Admin-User ingress header).
-- The username stays the fixed audit id stored in every *_by column; email is only the login name and may change.
-- Existing users get no email or password: a USER_ADMIN sets both before they can log in.

ALTER TABLE admin_users
    -- Login name, stored lower case. NULL = the user cannot log in yet
    ADD COLUMN email                    VARCHAR(254),
    -- BCrypt hash (60 chars). Never the password itself. NULL = no password set yet
    ADD COLUMN password_hash            VARCHAR(100),
    -- Set when a USER_ADMIN (or the bootstrap) sets the password: the user must choose their own before doing anything
    ADD COLUMN password_change_required BOOLEAN     NOT NULL DEFAULT FALSE,
    ADD COLUMN password_changed_at      TIMESTAMPTZ,
    -- Goes into every access token; raising it revokes all of the user's tokens (password change or reset)
    ADD COLUMN token_version            INTEGER     NOT NULL DEFAULT 0,
    -- Brute-force guard: consecutive failed logins, and the lock they caused
    ADD COLUMN failed_login_count       INTEGER     NOT NULL DEFAULT 0,
    ADD COLUMN locked_until             TIMESTAMPTZ,
    ADD COLUMN last_login_at            TIMESTAMPTZ,
    ADD CONSTRAINT uq_admin_users_email UNIQUE (email),
    -- One spelling per address, so the unique constraint is case-insensitive
    ADD CONSTRAINT ck_admin_users_email_lower
        CHECK (email = lower(email)),
    ADD CONSTRAINT ck_admin_users_email_format
        CHECK (email ~ '^[^@\s]+@[^@\s]+\.[^@\s]+$'),
    ADD CONSTRAINT ck_admin_users_failed_login_count
        CHECK (failed_login_count >= 0);
