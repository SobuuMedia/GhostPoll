-- GhostPoll MySQL schema
-- Run this once against your database before deploying.

CREATE TABLE IF NOT EXISTS polls (
    id             VARCHAR(36)  NOT NULL PRIMARY KEY,
    duration       INT          NOT NULL DEFAULT 24,
    scheduled_at   BIGINT       NOT NULL,
    multiple_choice TINYINT(1)  NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS poll_translations (
    id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    poll_id     VARCHAR(36)  NOT NULL,
    language    VARCHAR(10)  NOT NULL,
    question    TEXT         NOT NULL,
    options_json TEXT        NOT NULL,
    CONSTRAINT fk_pt_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS responses (
    id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
    poll_id     VARCHAR(36)  NOT NULL,
    answer      VARCHAR(200) NOT NULL,
    language    VARCHAR(10)  NOT NULL DEFAULT 'en',
    timestamp   BIGINT       NOT NULL,
    CONSTRAINT fk_resp_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Tokens are stored in the DB because PHP on shared hosting has no shared memory.
-- token is 64 hex chars (bin2hex of 32 random bytes)
-- Run this upgrade if upgrading from an older schema that lacks username/role columns:
--   DROP TABLE IF EXISTS sessions;
-- The CREATE below will work for fresh installs; for upgrades see MIGRATION.md.
CREATE TABLE IF NOT EXISTS sessions (
    token       VARCHAR(64)  NOT NULL PRIMARY KEY,
    username    VARCHAR(64)  NOT NULL,
    role        VARCHAR(16)  NOT NULL,
    expires_at  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Generic per-IP rate limiting (mirrors Ktor backend).
CREATE TABLE IF NOT EXISTS rate_limits (
    ip          VARCHAR(45)  NOT NULL,  -- supports IPv6
    action      VARCHAR(32)  NOT NULL,
    attempted_at BIGINT      NOT NULL,
    INDEX idx_ip_action_time (ip, action, attempted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Single project API key. Seeded automatically on first request; rotatable via admin endpoint.
-- key_value format: "gp_" + 64 hex chars (32 random bytes) = 67 chars total.
CREATE TABLE IF NOT EXISTS api_keys (
    key_value   VARCHAR(67)  NOT NULL PRIMARY KEY,
    created_at  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- User accounts for the admin dashboard.
-- The initial admin is seeded from ADMIN_USERNAME / ADMIN_PASSWORD constants.
CREATE TABLE IF NOT EXISTS users (
    username      VARCHAR(64)  NOT NULL PRIMARY KEY,
    password_hash VARCHAR(256) NOT NULL,
    role          VARCHAR(16)  NOT NULL,
    created_at    BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
