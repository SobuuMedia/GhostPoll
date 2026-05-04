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
                multiple_choice TINYINT(1)  NOT NULL DEFAULT 1
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS poll_translations (
                id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
                poll_id     VARCHAR(36)  NOT NULL,
                language    VARCHAR(10)  NOT NULL,
                question    TEXT         NOT NULL,
                options_json TEXT        NOT NULL,
                CONSTRAINT fk_pt_poll FOREIGN KEY (poll_id) REFERENCES polls(id) ON DELETE CASCADE
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS responses (
                id          INT          NOT NULL AUTO_INCREMENT PRIMARY KEY,
                poll_id     VARCHAR(36)  NOT NULL,
                answer      VARCHAR(200) NOT NULL,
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
        $pdo->exec(
            'CREATE TABLE IF NOT EXISTS api_keys (
                key_value  VARCHAR(67) NOT NULL PRIMARY KEY,
                created_at BIGINT      NOT NULL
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
            'CREATE TABLE IF NOT EXISTS rate_limits (
                ip          VARCHAR(45)  NOT NULL,
                action      VARCHAR(32)  NOT NULL,
                attempted_at BIGINT      NOT NULL,
                INDEX idx_ip_action_time (ip, action, attempted_at)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
        );

        // Verify required tables exist — fail fast if schema is missing.
        $requiredTables = ['polls', 'poll_translations', 'responses', 'sessions', 'api_keys', 'users', 'rate_limits'];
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
