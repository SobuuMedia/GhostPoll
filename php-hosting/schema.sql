-- GhostPoll MySQL schema (v2 — publishable-api-key hardening)
-- Run this once against your database before deploying.
-- Forward-only upgrade from v1: run migrations/2026_07_06_api_key_hardening.sql

-- ---------------------------------------------------------------------------
-- polls
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS polls (
    id             VARCHAR(36)  NOT NULL PRIMARY KEY,
    duration       INT          NOT NULL DEFAULT 24,
    scheduled_at   BIGINT       NOT NULL,
    multiple_choice TINYINT(1)  NOT NULL DEFAULT 1,
    allow_other    TINYINT(1)   NOT NULL DEFAULT 0,
    max_responses  INT          NULL,
    created_by     VARCHAR(64)  NULL,
    app_id         VARCHAR(36)  NULL,
    INDEX idx_polls_app (app_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS poll_translations (
    id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    poll_id     VARCHAR(36)  NOT NULL,
    language    VARCHAR(10)  NOT NULL,
    question    TEXT         NOT NULL,
    options_json TEXT        NOT NULL,
    other_label TEXT         NULL,
    CONSTRAINT fk_pt_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- responses (with dedup + install tracking columns)
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS responses (
    id               INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    poll_id          VARCHAR(36)  NOT NULL,
    answer           VARCHAR(200) NOT NULL,
    is_free_text     TINYINT(1)   NOT NULL DEFAULT 0,
    language         VARCHAR(10)  NOT NULL DEFAULT 'en',
    timestamp        BIGINT       NOT NULL,
    occurrence_count INT          NOT NULL DEFAULT 1,
    install_hash     CHAR(64)     NULL,
    first_seen_at    BIGINT       NOT NULL,
    INDEX idx_resp_dedup (poll_id, answer(50), language, is_free_text, install_hash, first_seen_at),
    CONSTRAINT fk_resp_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- responses_quarantine — quarantined responses for admin review
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS responses_quarantine (
    id               INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    poll_id          VARCHAR(36)  NOT NULL,
    answer           VARCHAR(200) NOT NULL,
    is_free_text     TINYINT(1)   NOT NULL DEFAULT 0,
    language         VARCHAR(10)  NOT NULL DEFAULT 'en',
    timestamp        BIGINT       NOT NULL,
    occurrence_count INT          NOT NULL DEFAULT 1,
    install_hash     CHAR(64)     NULL,
    first_seen_at    BIGINT       NOT NULL,
    reason           VARCHAR(32)  NOT NULL,
    quarantined_at   BIGINT       NOT NULL,
    INDEX idx_quar_poll (poll_id),
    INDEX idx_quar_reason (reason)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- sessions
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS sessions (
    token       VARCHAR(64)  NOT NULL PRIMARY KEY,
    username    VARCHAR(64)  NOT NULL,
    role        VARCHAR(16)  NOT NULL,
    expires_at  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- rate_limits — keyed on ip_hash (login) or bucket_key (api-key / install)
-- No raw IP is ever stored.
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS rate_limits (
    ip_hash      CHAR(64)      NOT NULL,
    action       VARCHAR(32)   NOT NULL,
    bucket_key   VARCHAR(128)  NULL,
    attempted_at BIGINT        NOT NULL,
    INDEX idx_iphash_action_time (ip_hash, action, attempted_at),
    INDEX idx_bucket_action_time (bucket_key, action, attempted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- apps — with install salt, daily quota, and origin allowlist
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS apps (
    id              VARCHAR(36)  NOT NULL PRIMARY KEY,
    name            VARCHAR(64)  NOT NULL,
    created_at      BIGINT       NOT NULL,
    created_by      VARCHAR(64)  NULL,
    install_salt    CHAR(64)     NOT NULL,
    daily_quota     INT          NOT NULL DEFAULT 10000,
    allowed_origins TEXT         NULL,
    UNIQUE KEY uniq_apps_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- app_api_keys — hashed key storage (raw key never persisted)
-- key_sha256 = SHA-256 of the "gp_…" raw key
-- key_last4  = last 4 characters for dashboard display
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS app_api_keys (
    key_sha256  CHAR(64)    NOT NULL PRIMARY KEY,
    app_id      VARCHAR(36) NOT NULL,
    key_last4   CHAR(4)     NOT NULL,
    created_at  BIGINT      NOT NULL,
    UNIQUE KEY uniq_app_id (app_id),
    CONSTRAINT fk_aak_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- app_api_keys_previous — 12-hour rotation grace window
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS app_api_keys_previous (
    key_sha256  CHAR(64)    NOT NULL PRIMARY KEY,
    app_id      VARCHAR(36) NOT NULL,
    key_last4   CHAR(4)     NOT NULL,
    created_at  BIGINT      NOT NULL,
    revokes_at  BIGINT      NOT NULL,
    INDEX idx_prev_revokes (revokes_at),
    CONSTRAINT fk_prev_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- app_assignments
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS app_assignments (
    app_id      VARCHAR(36)  NOT NULL,
    username    VARCHAR(64)  NOT NULL,
    PRIMARY KEY (app_id, username),
    CONSTRAINT fk_aa_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE,
    CONSTRAINT fk_aa_user FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- users
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS users (
    username      VARCHAR(64)  NOT NULL PRIMARY KEY,
    password_hash VARCHAR(256) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    created_at    BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- install_meta — per-install tracking (salt-hashed anonymousId)
-- Raw install id is NEVER stored anywhere.
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS install_meta (
    app_id              VARCHAR(36) NOT NULL,
    anonymous_id_hash   CHAR(64)    NOT NULL,
    first_seen_at       BIGINT      NOT NULL,
    last_seen_at        BIGINT      NOT NULL,
    event_count         INT         NOT NULL DEFAULT 0,
    revoked             TINYINT(1)  NOT NULL DEFAULT 0,
    PRIMARY KEY (app_id, anonymous_id_hash),
    CONSTRAINT fk_im_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- audit_log — ingest attempt audit trail (no PII: only key_last4 + install hash)
-- ---------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS audit_log (
    id                 BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    app_id             VARCHAR(36)  NOT NULL,
    key_last4          CHAR(4)      NOT NULL,
    anonymous_id_hash  CHAR(64)     NULL,
    action             VARCHAR(32)  NOT NULL,
    disposition        VARCHAR(32)  NOT NULL,
    ts                 BIGINT       NOT NULL,
    INDEX idx_audit_app_ts (app_id, ts)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
