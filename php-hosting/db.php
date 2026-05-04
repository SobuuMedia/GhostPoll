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
            PDO::ATTR_EMULATE_PREPARES   => true,
        ]);
        // Best-effort: create missing tables.
        // Silenced because shared-hosting DB users often lack DDL privileges —
        // in that case, run schema.sql manually in phpMyAdmin.

        // Migrate sessions table: old schema lacked username/role columns.
        // Probe with a SELECT first so we only migrate once, not every request.
        try {
            $needsMigration = false;
            try {
                $pdo->query('SELECT username, role FROM sessions LIMIT 0');
            } catch (\PDOException $e) {
                $needsMigration = true;
            }
            if ($needsMigration) {
                $pdo->exec('DROP TABLE IF EXISTS sessions');
                $pdo->exec(
                    'CREATE TABLE sessions (
                        token      VARCHAR(64) NOT NULL PRIMARY KEY,
                        username   VARCHAR(64) NOT NULL,
                        role       VARCHAR(16) NOT NULL,
                        expires_at BIGINT      NOT NULL
                    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
                );
            }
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
        try {
            $pdo->exec(
                'CREATE TABLE IF NOT EXISTS users (
                    username      VARCHAR(64)  NOT NULL PRIMARY KEY,
                    password_hash VARCHAR(256) NOT NULL,
                    role          VARCHAR(16)  NOT NULL,
                    created_at    BIGINT       NOT NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4'
            );
        } catch (\PDOException $ignored) {
        }
    }
    return $pdo;
}
