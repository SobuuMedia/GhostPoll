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
        // Best-effort: create login_attempts if it doesn't exist yet.
        // Silenced because shared-hosting DB users often lack DDL privileges —
        // in that case, run schema.sql manually in phpMyAdmin.
        try {
            $pdo->exec(
                'CREATE TABLE IF NOT EXISTS login_attempts (
                    ip           VARCHAR(45) NOT NULL,
                    attempted_at BIGINT      NOT NULL,
                    INDEX idx_ip_time (ip, attempted_at)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
            );
        } catch (\PDOException $ignored) {
        }
        try {
            $pdo->exec(
                'CREATE TABLE IF NOT EXISTS api_keys (
                    key_value  VARCHAR(67) NOT NULL PRIMARY KEY,
                    created_at BIGINT      NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
            );
        } catch (\PDOException $ignored) {
        }
    }
    return $pdo;
}
