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
CREATE TABLE IF NOT EXISTS sessions (
    token       VARCHAR(64)  NOT NULL PRIMARY KEY,
    expires_at  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- IP-based login rate limiting (mirrors Ktor: max 10 attempts per minute).
CREATE TABLE IF NOT EXISTS login_attempts (
    ip          VARCHAR(45)  NOT NULL,  -- supports IPv6
    attempted_at BIGINT      NOT NULL,
    INDEX idx_ip_time (ip, attempted_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Single project API key. Seeded automatically on first request; rotatable via admin endpoint.
-- key_value format: "gp_" + 64 hex chars (32 random bytes) = 67 chars total.
CREATE TABLE IF NOT EXISTS api_keys (
    key_value   VARCHAR(67)  NOT NULL PRIMARY KEY,
    created_at  BIGINT       NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
