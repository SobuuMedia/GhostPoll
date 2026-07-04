<?php
require_once __DIR__ . '/config.php';

function get_db(): PDO {
    static $pdo = null;
    if ($pdo === null) {
        $dsn = sprintf(
            'mysql:host=%s;dbname=%s;charset=%s',
            DB_HOST, DB_NAME, DB_CHARSET
        );
        $pdo = new PDO($dsn, DB_USER, DB_PASS, [
            PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES   => false,
        ]);

        // Create core tables if they don't exist.
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS polls (
                id             VARCHAR(36)  NOT NULL PRIMARY KEY,
                duration       INT          NOT NULL DEFAULT 24,
                scheduled_at   BIGINT       NOT NULL,
                multiple_choice TINYINT(1)  NOT NULL DEFAULT 1,
                allow_other    TINYINT(1)   NOT NULL DEFAULT 0,
                created_by     VARCHAR(64)  NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS poll_translations (
                id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
                poll_id     VARCHAR(36)  NOT NULL,
                language    VARCHAR(10)  NOT NULL,
                question    TEXT         NOT NULL,
                options_json TEXT        NOT NULL,
                other_label TEXT         NULL,
                CONSTRAINT fk_pt_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS responses (
                id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
                poll_id     VARCHAR(36)  NOT NULL,
                answer      VARCHAR(200) NOT NULL,
                is_free_text TINYINT(1)  NOT NULL DEFAULT 0,
                language    VARCHAR(10)  NOT NULL DEFAULT \'en\',
                timestamp   BIGINT       NOT NULL,
                CONSTRAINT fk_resp_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS sessions (
                token       VARCHAR(64) NOT NULL PRIMARY KEY,
                username    VARCHAR(64) NOT NULL,
                role        VARCHAR(16) NOT NULL,
                expires_at  BIGINT      NOT NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        // Migrate old sessions tables that lacked username/role columns.
        try {
            $pdo->exec("ALTER TABLE sessions ADD COLUMN IF NOT EXISTS username VARCHAR(64) NOT NULL DEFAULT ''");
            $pdo->exec("ALTER TABLE sessions ADD COLUMN IF NOT EXISTS role VARCHAR(16) NOT NULL DEFAULT ''");
        } catch (\PDOException $e) {
            // IF NOT EXISTS may not be available on older MySQL; ignore and verify below.
        }
        // Write-in ("Other") support: add columns to pre-existing polls/responses tables.
        // See MIGRATION.md for the manual upgrade path if IF NOT EXISTS is unsupported.
        try {
            $pdo->exec('ALTER TABLE polls ADD COLUMN IF NOT EXISTS allow_other TINYINT(1) NOT NULL DEFAULT 0');
            $pdo->exec('ALTER TABLE polls ADD COLUMN IF NOT EXISTS created_by VARCHAR(64) NULL');
            $pdo->exec('ALTER TABLE responses ADD COLUMN IF NOT EXISTS is_free_text TINYINT(1) NOT NULL DEFAULT 0');
            $pdo->exec('ALTER TABLE poll_translations ADD COLUMN IF NOT EXISTS other_label TEXT NULL');
        } catch (\PDOException $e) {
            // IF NOT EXISTS may not be available on older MySQL; ignore (fresh installs already have it).
        }
        // Hard cutover: drop the legacy single-key table if present. Existing SDK
        // consumers will receive 401 until the admin creates new apps via the
        // dashboard. See MIGRATION_APPS.md.
        try {
            $pdo->exec('DROP TABLE IF EXISTS api_keys');
        } catch (\PDOException $e) {
            // Best effort — proceed even if the host disallows DROP.
        }
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS apps (
                id          VARCHAR(36)  NOT NULL PRIMARY KEY,
                name        VARCHAR(64)  NOT NULL,
                created_at  BIGINT       NOT NULL,
                created_by  VARCHAR(64)  NULL,
                UNIQUE KEY uniq_apps_name (name)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS app_api_keys (
                key_value   VARCHAR(67)  NOT NULL PRIMARY KEY,
                app_id      VARCHAR(36)  NOT NULL,
                created_at  BIGINT       NOT NULL,
                UNIQUE KEY uniq_app_id (app_id),
                CONSTRAINT fk_aak_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS users (
                username      VARCHAR(64)  NOT NULL PRIMARY KEY,
                password_hash VARCHAR(256) NOT NULL,
                role          VARCHAR(16)  NOT NULL,
                created_at    BIGINT       NOT NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS app_assignments (
                app_id      VARCHAR(36)  NOT NULL,
                username    VARCHAR(64)  NOT NULL,
                PRIMARY KEY (app_id, username),
                CONSTRAINT fk_aa_app FOREIGN KEY (app_id) REFERENCES apps(id) ON DELETE CASCADE,
                CONSTRAINT fk_aa_user FOREIGN KEY (username) REFERENCES users(username) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS rate_limits (
                ip          VARCHAR(45)  NOT NULL,
                action      VARCHAR(32)  NOT NULL,
                attempted_at BIGINT      NOT NULL,
                INDEX idx_ip_action_time (ip, action, attempted_at)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );

        // Verify required tables exist — fail fast if schema is missing.
        $requiredTables = ['polls', 'poll_translations', 'responses', 'sessions', 'apps', 'app_api_keys', 'app_assignments', 'users', 'rate_limits'];
        $existing = $pdo->query('SHOW TABLES')->fetchAll(PDO::FETCH_COLUMN);
        $missing = array_diff($requiredTables, $existing);
        if (!empty($missing)) {
            throw new \RuntimeException(
                'Missing required tables: ' . implode(', ', $missing) .
                '. Please run schema.sql against this database before deploying.'
            );
        }
    }
    return $pdo;
}
