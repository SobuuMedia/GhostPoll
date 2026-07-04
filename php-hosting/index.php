<?php
declare(strict_types=1);
require_once __DIR__ . '/config.php';
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/serialization.php';

// ---------------------------------------------------------------------------
// Global exception handler — prevents PDO/internal errors leaking to the client
// ---------------------------------------------------------------------------

set_exception_handler(function (Throwable $e): void {
    if (!headers_sent()) {
        http_response_code(500);
        header('Content-Type: application/json; charset=utf-8');
    }
    echo json_encode(['error' => 'Internal server error']);
    exit;
});

// ---------------------------------------------------------------------------
// Constants
// ---------------------------------------------------------------------------

const TOKEN_TTL_MS = 8 * 60 * 60 * 1000; // 8 hours in ms

const ALLOWED_LANGUAGES = ['en', 'es', 'fr', 'de', 'pt', 'it', 'zh', 'ja', 'ko', 'ar'];

const VALID_ROLES = ['admin', 'editor', 'viewer'];

// ---------------------------------------------------------------------------
// Bootstrap: security headers on every response
// ---------------------------------------------------------------------------

header('Content-Type: application/json; charset=utf-8');
header('X-Content-Type-Options: nosniff');
header('X-Frame-Options: DENY');
header('X-XSS-Protection: 1; mode=block');
header('Referrer-Policy: strict-origin-when-cross-origin');
header('Cache-Control: no-store');
header("Content-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self';");

// CORS
// Set ALLOWED_ORIGIN in config.php. If unset, only localhost origins are
// allowed for development. Requests from other origins are denied.
$origin = ALLOWED_ORIGIN;
if ($origin !== null) {
    header("Access-Control-Allow-Origin: $origin");
    header('Vary: Origin');
} else {
    $requestOrigin = $_SERVER['HTTP_ORIGIN'] ?? '';
    if ($requestOrigin !== '' && preg_match('#^https?://localhost(:\d+)?$#', $requestOrigin)) {
        header("Access-Control-Allow-Origin: $requestOrigin");
        header('Vary: Origin');
    }
}
header('Access-Control-Allow-Headers: Content-Type, Authorization');
header('Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS');

// Pre-flight
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

// ---------------------------------------------------------------------------
// Seed initial admin user on first run
// ---------------------------------------------------------------------------

$db = get_db();
$userStmt = $db->query('SELECT COUNT(*) FROM users');
if ((int) $userStmt->fetchColumn() === 0) {
    $stmt = $db->prepare(
        'INSERT INTO users (username, password_hash, role, created_at) VALUES (?, ?, ?, ?)'
    );
    $stmt->execute([
        ADMIN_USERNAME,
        password_hash(ADMIN_PASSWORD, PASSWORD_BCRYPT),
        'admin',
        now_ms(),
    ]);
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

function json_out(int $status, mixed $data): never {
    http_response_code($status);
    echo json_encode($data, JSON_UNESCAPED_UNICODE);
    exit;
}

function error_out(int $status, string $message): never {
    json_out($status, ['error' => $message]);
}

/** Cryptographically secure random token for session use. */
function secure_token(): string {
    return bin2hex(random_bytes(32)); // 64 hex chars, 256 bits of entropy
}

/** UUID v4 for poll IDs. */
function uuid(): string {
    $data = random_bytes(16);
    $data[6] = chr(ord($data[6]) & 0x0f | 0x40);
    $data[8] = chr(ord($data[8]) & 0x3f | 0x80);
    return vsprintf('%s%s-%s-%s-%s-%s%s%s', str_split(bin2hex($data), 4));
}

const MAX_BODY_BYTES = 65536; // 64 KB — plenty for any valid poll payload

function body(): array {
    $len = (int) ($_SERVER['CONTENT_LENGTH'] ?? 0);
    if ($len > MAX_BODY_BYTES) error_out(413, 'Request body too large');
    $raw = file_get_contents('php://input', length: MAX_BODY_BYTES + 1);
    if ($raw === '' || $raw === false) return [];
    if (strlen($raw) > MAX_BODY_BYTES) error_out(413, 'Request body too large');
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) error_out(400, 'Invalid JSON body');
    return $decoded;
}

/**
 * Generic per-IP rate limiter using the database.
 *
 * @param string $ip      Client IP address.
 * @param string $action  Action identifier (e.g. 'login', 'response').
 * @param int    $limit   Max allowed attempts within the window.
 * @param int    $windowMs Window size in milliseconds.
 */
function rate_limit_check(string $ip, string $action, int $limit, int $windowMs): void {
    $db = get_db();
    $windowStart = now_ms() - $windowMs;
    $db->prepare('DELETE FROM rate_limits WHERE attempted_at < ?')->execute([$windowStart]);
    $countStmt = $db->prepare('SELECT COUNT(*) FROM rate_limits WHERE ip = ? AND action = ? AND attempted_at >= ?');
    $countStmt->execute([$ip, $action, $windowStart]);
    if ((int) $countStmt->fetchColumn() >= $limit) {
        http_response_code(429);
        header('Retry-After: ' . (int) ceil($windowMs / 1000));
        echo json_encode(['error' => 'Too many requests. Try again later.']);
        exit;
    }
    $db->prepare('INSERT INTO rate_limits (ip, action, attempted_at) VALUES (?, ?, ?)')->execute([$ip, $action, now_ms()]);
}

// ---------------------------------------------------------------------------
// API key helpers
// ---------------------------------------------------------------------------

/** Generates a new API key: "gp_" + 64 hex chars (32 random bytes). */
function generate_api_key(): string {
    return 'gp_' . bin2hex(random_bytes(32));
}

/** Generates a UUIDv4 string, matching the Ktor server's app id format. */
function generate_app_id(): string {
    $b = random_bytes(16);
    $b[6] = chr((ord($b[6]) & 0x0f) | 0x40);
    $b[8] = chr((ord($b[8]) & 0x3f) | 0x80);
    $h = bin2hex($b);
    return sprintf(
        '%s-%s-%s-%s-%s',
        substr($h, 0, 8),
        substr($h, 8, 4),
        substr($h, 12, 4),
        substr($h, 16, 4),
        substr($h, 20)
    );
}

/** Mask an API key for display — all chars blocked except the last 4. */
function mask_api_key(string $key): string {
    $len = mb_strlen($key, 'UTF-8');
    return $len <= 4 ? $key : str_repeat('•', $len - 4) . mb_substr($key, -4, null, 'UTF-8');
}

/** Returns true if the given key matches any registered app's active key. */
function is_valid_api_key(?string $key): bool {
    if ($key === null || $key === '') return false;
    $db   = get_db();
    $stmt = $db->prepare('SELECT 1 FROM app_api_keys WHERE key_value = ? LIMIT 1');
    $stmt->execute([$key]);
    return (bool) $stmt->fetchColumn();
}

function require_api_key(): void {
    $key = $_SERVER['HTTP_X_GHOSTPOLL_KEY'] ?? null;
    if (!is_valid_api_key($key)) {
        error_out(401, 'Invalid or missing API key');
    }
}

// ---------------------------------------------------------------------------
// Session helpers (DB-backed because shared hosting has no shared memory)
// ---------------------------------------------------------------------------

/**
 * Finds a valid (non-expired) session, pruning expired sessions as a side-effect.
 * Returns the session row as an associative array, or null if not found/expired.
 */
function get_session(?string $token): ?array {
    if ($token === null || $token === '') return null;
    $db  = get_db();
    $now = now_ms();
    // Prune expired sessions
    $db->prepare('DELETE FROM sessions WHERE expires_at < ?')->execute([$now]);
    $stmt = $db->prepare('SELECT token, username, role, expires_at FROM sessions WHERE token = ? LIMIT 1');
    $stmt->execute([$token]);
    $row = $stmt->fetch();
    return $row !== false ? $row : null;
}

function bearer_token(): ?string {
    // Apache on shared hosting strips Authorization before PHP sees it (cgi-fcgi
    // SAPI). The .htaccess SetEnvIf forwards it as HTTP_AUTHORIZATION, but each
    // internal rewrite prepends another REDIRECT_ prefix. Some hosts have a
    // vhost-level rewrite on top of the .htaccess one — so the env var can end
    // up as REDIRECT_REDIRECT_HTTP_AUTHORIZATION (or deeper). Walk every key
    // that ends in HTTP_AUTHORIZATION to be agnostic to depth.
    foreach ($_SERVER as $k => $v) {
        if (is_string($v) && $v !== '' && str_ends_with($k, 'HTTP_AUTHORIZATION')) {
            if (str_starts_with($v, 'Bearer ')) {
                $token = trim(substr($v, 7));
                if ($token !== '') return $token;
            }
        }
    }
    // Fallback: read the raw header directly (works on apache2handler / mod_php).
    if (function_exists('apache_request_headers')) {
        $headers = apache_request_headers();
        $auth = $headers['Authorization'] ?? $headers['authorization'] ?? '';
        if ($auth !== '' && str_starts_with($auth, 'Bearer ')) {
            $token = trim(substr($auth, 7));
            return $token !== '' ? $token : null;
        }
    }
    return null;
}

/**
 * Validates the Bearer token and checks the session's role against the allowed list.
 * Responds with 401 or 403 and returns false on failure.
 * Returns the session row on success.
 */
function require_role(string ...$allowedRoles): array {
    $token   = bearer_token();
    $session = get_session($token);
    if ($session === null) {
        error_out(401, 'Unauthorized');
    }
    if (!in_array($session['role'], $allowedRoles, true)) {
        error_out(403, 'Insufficient permissions');
    }
    return $session;
}

// ---------------------------------------------------------------------------
// Validation
// ---------------------------------------------------------------------------

function validate_create_poll(array $req): ?string {
    if (empty($req['translations'])) return 'At least one translation is required';
    $duration = $req['duration'] ?? 24;
    if (!is_int($duration) || $duration < 1 || $duration > 168)
        return 'Duration must be between 1 and 168 hours';
    if (!isset($req['scheduledAt']) || !is_int($req['scheduledAt']))
        return 'scheduledAt is required and must be a number';
    foreach ($req['translations'] as $t) {
        if (!is_array($t)) return 'Each translation must be an object';
        if (!in_array($t['language'] ?? '', ALLOWED_LANGUAGES, true))
            return 'Unsupported language: ' . ($t['language'] ?? '');
        $q = trim($t['question'] ?? '');
        if ($q === '') return 'Question cannot be empty';
        if (mb_strlen($q) > 500) return 'Question must be at most 500 characters';
        $opts = $t['options'] ?? [];
        if (!is_array($opts) || count($opts) < 2) return 'At least 2 options are required';
        if (count($opts) > 10) return 'At most 10 options are allowed';
        foreach ($opts as $opt) {
            if (trim((string) $opt) === '') return 'Option text cannot be empty';
            if (mb_strlen((string) $opt) > 200) return 'Option must be at most 200 characters';
        }
        if (isset($t['otherLabel']) && $t['otherLabel'] !== null
            && mb_strlen((string) $t['otherLabel']) > 200)
            return 'Other label must be at most 200 characters';
    }
    return null;
}

function validate_poll_response(array $req): ?string {
    $answer = trim($req['answer'] ?? '');
    if ($answer === '') return 'Answer cannot be empty';
    if (mb_strlen($answer) > 200) return 'Answer must be at most 200 characters';
    $lang = $req['language'] ?? 'en';
    if (!in_array($lang, ALLOWED_LANGUAGES, true)) return 'Unsupported language: ' . $lang;
    return null;
}

// ---------------------------------------------------------------------------
// DB read helpers
// ---------------------------------------------------------------------------

function fetch_polls(?string $language): array {
    $db       = get_db();
    $pollStmt = $db->query('SELECT * FROM polls');
    $polls    = [];
    foreach ($pollStmt->fetchAll() as $row) {
        $tStmt = $db->prepare(
            'SELECT language, question, options_json, other_label FROM poll_translations WHERE poll_id = ?'
        );
        $tStmt->execute([$row['id']]);
        $tRows = $tStmt->fetchAll();
        if ($language !== null) {
            $tRows = array_values(array_filter($tRows, fn($t) => $t['language'] === $language));
            if (empty($tRows)) continue; // skip polls with no matching language
        }
        $translations = array_map(fn($t) => [
            'language'   => $t['language'],
            'question'   => $t['question'],
            'options'    => json_decode($t['options_json'], true),
            'otherLabel' => $t['other_label'],
        ], $tRows);
        $polls[] = build_poll($row, $translations);
    }
    return $polls;
}

// ---------------------------------------------------------------------------
// User helpers
// ---------------------------------------------------------------------------

function fetch_users(): array {
    $db   = get_db();
    // Alias to camelCase so the JSON wire format matches the rest of the API
    // (scheduledAt, expiresAt, multipleChoice, etc.) and the Kotlin client's
    // UserInfo.createdAt field deserializes without a SerialName annotation.
    $stmt = $db->query('SELECT username, role, created_at AS createdAt FROM users');
    return $stmt->fetchAll();
}

function find_user(string $username): ?array {
    $db   = get_db();
    $stmt = $db->prepare('SELECT username, role, created_at, password_hash FROM users WHERE username = ? LIMIT 1');
    $stmt->execute([$username]);
    $row = $stmt->fetch();
    return $row !== false ? $row : null;
}

function count_role(string $role): int {
    $db   = get_db();
    $stmt = $db->prepare('SELECT COUNT(*) FROM users WHERE role = ?');
    $stmt->execute([$role]);
    return (int) $stmt->fetchColumn();
}

// ---------------------------------------------------------------------------
// Router
// ---------------------------------------------------------------------------

$method = $_SERVER['REQUEST_METHOD'];
// Strip query string and leading slash from the path
$path = parse_url($_SERVER['REQUEST_URI'], PHP_URL_PATH);
$path = '/' . ltrim($path, '/');
// If deployed in a sub-directory, strip the sub-directory prefix.
$base = rtrim(dirname($_SERVER['SCRIPT_NAME']), '/');
if ($base !== '' && str_starts_with($path, $base)) {
    $path = substr($path, strlen($base));
}
if ($path === '') $path = '/';

// Match /polls/{id}/responses  or  /admin/polls/{id}/results  or  /admin/polls/{id}
// Note: PHP preg_match populates ALL capture groups; unmatched alternatives become ''.
// We must check $matches[N] !== '' to know which alternative matched.
preg_match(
    '#^(/polls/([^/]+)/responses|/admin/polls/([^/]+)/results|/admin/polls/([^/]+)|/admin/users/([^/]+)|/admin/apps/([^/]+)/api-key|/admin/apps/([^/]+)/rotate-key|/admin/apps/([^/]+)|/admin/apps/([^/]+)/assign/([^/]+)|/admin/apps/([^/]+)/assign)$#',
    $path,
    $matches
);

// ---- GET /health ----
if ($method === 'GET' && $path === '/health') {
    json_out(200, ['status' => 'ok']);
}

// ---- POST /auth/login ----
if ($method === 'POST' && $path === '/auth/login') {
    // Rate limit: max 10 login attempts per IP per minute (mirrors Ktor backend).
    $ip = $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0';
    rate_limit_check($ip, 'login', 10, 60_000);

    $req      = body();
    $username = trim($req['username'] ?? '');
    $password = trim($req['password'] ?? '');
    if ($username === '' || $password === '') {
        error_out(400, 'Username and password are required');
    }

    $user = find_user($username);
    if ($user === null || !password_verify($password, $user['password_hash'])) {
        error_out(401, 'Invalid credentials');
    }

    $token = secure_token();
    $expires = now_ms() + TOKEN_TTL_MS;
    $db->prepare('INSERT INTO sessions (token, username, role, expires_at) VALUES (?, ?, ?, ?)')
       ->execute([$token, $user['username'], $user['role'], $expires]);

    json_out(200, [
        'token' => $token,
        'role' => $user['role'],
    ]);
}

// ---- GET /polls ----
if ($method === 'GET' && $path === '/polls') {
    require_api_key();
    $lang = $_GET['lang'] ?? null;
    if ($lang !== null && !in_array($lang, ALLOWED_LANGUAGES, true)) {
        error_out(400, 'Unsupported language: ' . $lang);
    }
    json_out(200, fetch_polls($lang));
}

// ---- POST /polls/{id}/responses ----
if ($method === 'POST' && isset($matches[1]) && $matches[1] !== '' && str_ends_with($matches[1], '/responses')) {
    require_api_key();
    $ip = $_SERVER['REMOTE_ADDR'] ?? '0.0.0.0';
    rate_limit_check($ip, 'response', 30, 60_000);
    $pollId = $matches[2];
    $req    = body();
    $err    = validate_poll_response($req);
    if ($err !== null) error_out(400, $err);
    $db = get_db();
    $isFreeText = isset($req['isFreeText']) ? (bool) $req['isFreeText'] : false;
    $db->prepare(
        'INSERT INTO responses (poll_id, answer, is_free_text, language, timestamp) VALUES (?, ?, ?, ?, ?)'
    )->execute([
        $pollId,
        trim($req['answer']),
        $isFreeText ? 1 : 0,
        $req['language'] ?? 'en',
        now_ms(),
    ]);
    json_out(200, ['status' => 'ok']);
}

// ---- GET /admin/polls ----
if ($method === 'GET' && $path === '/admin/polls') {
    require_role('admin', 'editor', 'viewer');
    json_out(200, fetch_polls(null));
}

// ---- POST /admin/polls ----
if ($method === 'POST' && $path === '/admin/polls') {
    $session = require_role('admin', 'editor');
    $req = body();
    $err = validate_create_poll($req);
    if ($err !== null) error_out(400, $err);

    $id         = uuid();
    $duration   = $req['duration'] ?? 24;
    $schedAt    = (int) $req['scheduledAt'];
    $multi      = isset($req['multipleChoice']) ? (bool) $req['multipleChoice'] : true;
    $allowOther = isset($req['allowOther']) ? (bool) $req['allowOther'] : false;
    $createdBy  = $session['username'] ?? null;
    $db         = get_db();

    $db->prepare(
        'INSERT INTO polls (id, duration, scheduled_at, multiple_choice, allow_other, created_by)
         VALUES (?, ?, ?, ?, ?, ?)'
    )->execute([$id, $duration, $schedAt, $multi ? 1 : 0, $allowOther ? 1 : 0, $createdBy]);

    // Normalises a translation's optional "Other" label: trimmed, blank → null.
    $normOtherLabel = function (array $t): ?string {
        if (!isset($t['otherLabel']) || $t['otherLabel'] === null) return null;
        $label = trim((string) $t['otherLabel']);
        return $label === '' ? null : $label;
    };

    foreach ($req['translations'] as $t) {
        $db->prepare(
            'INSERT INTO poll_translations (poll_id, language, question, options_json, other_label)
             VALUES (?, ?, ?, ?, ?)'
        )->execute([
            $id,
            $t['language'],
            trim($t['question']),
            json_encode($t['options']),
            $normOtherLabel($t),
        ]);
    }

    $translations = array_map(fn($t) => [
        'language'   => $t['language'],
        'question'   => trim($t['question']),
        'options'    => $t['options'],
        'otherLabel' => $normOtherLabel($t),
    ], $req['translations']);

    json_out(201, build_poll(
        [
            'id'             => $id,
            'duration'       => $duration,
            'scheduled_at'   => $schedAt,
            'multiple_choice' => $multi,
            'allow_other'    => $allowOther,
            'created_by'     => $createdBy,
        ],
        $translations
    ));
}

// ---- GET /admin/polls/{id}/results ----
if ($method === 'GET' && isset($matches[3]) && $matches[3] !== '') {
    require_role('admin', 'editor', 'viewer');
    $pollId = $matches[3];
    $db     = get_db();
    $stmt   = $db->prepare('SELECT answer, is_free_text, language FROM responses WHERE poll_id = ?');
    $stmt->execute([$pollId]);
    $results           = [];
    $byLanguage        = [];
    $resultsByLanguage = [];
    $writeIns          = [];
    foreach ($stmt->fetchAll() as $row) {
        $a = $row['answer'];
        $l = $row['language'];
        // Per-language totals count every response, write-ins included.
        $byLanguage[$l] = ($byLanguage[$l] ?? 0) + 1;
        if (!empty($row['is_free_text'])) {
            // Free-text ("Other") write-ins are collected separately so each unique
            // typed answer does not fragment the fixed-option aggregation.
            $writeIns[] = $a;
            continue;
        }
        $results[$a]               = ($results[$a] ?? 0) + 1;
        $resultsByLanguage[$a][$l] = ($resultsByLanguage[$a][$l] ?? 0) + 1;
    }
    // Cast to object so empty maps serialise as {} instead of []
    json_out(200, [
        'pollId'            => $pollId,
        'results'           => empty($results)           ? new stdClass() : $results,
        'byLanguage'        => empty($byLanguage)        ? new stdClass() : $byLanguage,
        'resultsByLanguage' => empty($resultsByLanguage) ? new stdClass() : (object) array_map(
            fn($inner) => (object) $inner,
            $resultsByLanguage
        ),
        'writeIns'          => $writeIns,
    ]);
}

// ---- DELETE /admin/polls/{id} ----
if ($method === 'DELETE' && isset($matches[4]) && $matches[4] !== '') {
    require_role('admin', 'editor');
    $pollId = $matches[4];
    $db     = get_db();
    $db->prepare('DELETE FROM polls WHERE id = ?')->execute([$pollId]);
    json_out(200, ['status' => 'ok']);
}

// ---- GET /admin/apps ----
if ($method === 'GET' && $path === '/admin/apps') {
    $session = require_role('admin', 'editor', 'viewer');
    $db = get_db();
    $isAdmin = ($session['role'] === 'admin');
    $rows = $db->query(
        'SELECT a.id, a.name, a.created_at AS createdAt, a.created_by AS createdBy,
                k.key_value AS keyValue,
                GROUP_CONCAT(aa.username SEPARATOR \',\') AS assignedTo
         FROM apps a
         LEFT JOIN app_api_keys k ON k.app_id = a.id
         LEFT JOIN app_assignments aa ON aa.app_id = a.id
         GROUP BY a.id, a.name, a.created_at, a.created_by, k.key_value
         ORDER BY a.created_at DESC'
    )->fetchAll();
    $out = [];
    foreach ($rows as $r) {
        $assigned = $r['assignedTo'] ? explode(',', $r['assignedTo']) : [];
        if (!$isAdmin && !in_array($session['username'], $assigned, true)) {
            continue;
        }
        $out[] = [
            'id'        => $r['id'],
            'name'      => $r['name'],
            'createdAt' => (int) $r['createdAt'],
            'createdBy' => $r['createdBy'],
            'maskedKey' => mask_api_key((string) ($r['keyValue'] ?? '')),
            'assignedTo' => $assigned,
        ];
    }
    json_out(200, $out);
}

// ---- POST /admin/apps ----
if ($method === 'POST' && $path === '/admin/apps') {
    $session = require_role('admin');
    $req  = body();
    $name = trim($req['name'] ?? '');
    if (mb_strlen($name) < 3 || mb_strlen($name) > 64) {
        error_out(400, 'Name must be between 3 and 64 characters');
    }
    $db = get_db();
    $exists = $db->prepare('SELECT 1 FROM apps WHERE name = ? LIMIT 1');
    $exists->execute([$name]);
    if ($exists->fetchColumn()) {
        error_out(409, 'App name already in use');
    }
    $newId  = generate_app_id();
    $newKey = generate_api_key();
    $now    = now_ms();
    $createdBy = $session['username'] ?? null;
    $db->beginTransaction();
    try {
        $db->prepare('INSERT INTO apps (id, name, created_at, created_by) VALUES (?, ?, ?, ?)')
           ->execute([$newId, $name, $now, $createdBy]);
        $db->prepare('INSERT INTO app_api_keys (key_value, app_id, created_at) VALUES (?, ?, ?)')
           ->execute([$newKey, $newId, $now]);
        $assignedTo = $req['assignedTo'] ?? [];
        if (is_array($assignedTo)) {
            foreach ($assignedTo as $username) {
                if (!is_string($username) || $username === '') continue;
                $stmtUser = $db->prepare('SELECT 1 FROM users WHERE username = ? LIMIT 1');
                $stmtUser->execute([$username]);
                if ($stmtUser->fetchColumn()) {
                    $db->prepare('INSERT INTO app_assignments (app_id, username) VALUES (?, ?)')
                       ->execute([$newId, $username]);
                }
            }
        }
        $db->commit();
    } catch (\PDOException $e) {
        $db->rollBack();
        throw $e;
    }
    error_log('AUDIT: ' . ($createdBy ?? '?') . ' created app ' . $newId . ' (name=' . $name . ')');
    json_out(200, [
        'id'        => $newId,
        'name'      => $name,
        'createdAt' => $now,
        'createdBy' => $createdBy,
        'apiKey'    => $newKey,
        'assignedTo' => $assignedTo,
    ]);
}

// ---- GET /admin/apps/{id}/api-key ----
if ($method === 'GET' && isset($matches[6]) && $matches[6] !== '') {
    require_role('admin');
    $appId = $matches[6];
    $db    = get_db();
    $stmt  = $db->prepare('SELECT key_value FROM app_api_keys WHERE app_id = ? LIMIT 1');
    $stmt->execute([$appId]);
    $key = $stmt->fetchColumn();
    if ($key === false) {
        error_out(404, 'App not found');
    }
    json_out(200, ['key' => $key]);
}

// ---- POST /admin/apps/{id}/rotate-key ----
if ($method === 'POST' && isset($matches[7]) && $matches[7] !== '') {
    $session = require_role('admin');
    $appId = $matches[7];
    $db    = get_db();
    $stmt  = $db->prepare('SELECT 1 FROM apps WHERE id = ? LIMIT 1');
    $stmt->execute([$appId]);
    if (!$stmt->fetchColumn()) {
        error_out(404, 'App not found');
    }
    $newKey = generate_api_key();
    $db->beginTransaction();
    try {
        $db->prepare('DELETE FROM app_api_keys WHERE app_id = ?')->execute([$appId]);
        $db->prepare('INSERT INTO app_api_keys (key_value, app_id, created_at) VALUES (?, ?, ?)')
           ->execute([$newKey, $appId, now_ms()]);
        $db->commit();
    } catch (\PDOException $e) {
        $db->rollBack();
        throw $e;
    }
    error_log('AUDIT: ' . ($session['username'] ?? '?') . ' rotated API key for app ' . $appId);
    json_out(200, ['key' => $newKey]);
}

// ---- DELETE /admin/apps/{id} ----
if ($method === 'DELETE' && isset($matches[8]) && $matches[8] !== '') {
    $session = require_role('admin');
    $appId = $matches[8];
    $db    = get_db();
    $stmt  = $db->prepare('SELECT 1 FROM apps WHERE id = ? LIMIT 1');
    $stmt->execute([$appId]);
    if (!$stmt->fetchColumn()) {
        error_out(404, 'App not found');
    }
    // ON DELETE CASCADE removes the matching app_api_keys row.
    $db->prepare('DELETE FROM apps WHERE id = ?')->execute([$appId]);
    error_log('AUDIT: ' . ($session['username'] ?? '?') . ' deleted app ' . $appId);
    json_out(200, ['status' => 'ok']);
}

// ---- POST /admin/apps/{id}/assign ----
if ($method === 'POST' && isset($matches[11]) && $matches[11] !== '') {
    require_role('admin');
    $appId = $matches[11];
    $req   = body();
    $username = trim($req['username'] ?? '');
    if ($username === '') {
        error_out(400, 'Missing username');
    }
    $db    = get_db();
    $stmt  = $db->prepare('SELECT 1 FROM apps WHERE id = ? LIMIT 1');
    $stmt->execute([$appId]);
    if (!$stmt->fetchColumn()) {
        error_out(404, 'App not found');
    }
    // Ignore duplicate assignments gracefully
    $stmt = $db->prepare('SELECT 1 FROM app_assignments WHERE app_id = ? AND username = ? LIMIT 1');
    $stmt->execute([$appId, $username]);
    if (!$stmt->fetchColumn()) {
        $db->prepare('INSERT INTO app_assignments (app_id, username) VALUES (?, ?)')
           ->execute([$appId, $username]);
    }
    json_out(200, ['status' => 'ok']);
}

// ---- DELETE /admin/apps/{id}/assign/{username} ----
if ($method === 'DELETE' && isset($matches[9]) && $matches[9] !== '' && isset($matches[10]) && $matches[10] !== '') {
    require_role('admin');
    $appId    = $matches[9];
    $username = $matches[10];
    $db       = get_db();
    $db->prepare('DELETE FROM app_assignments WHERE app_id = ? AND username = ?')
       ->execute([$appId, $username]);
    json_out(200, ['status' => 'ok']);
}

// ---- GET /admin/users ----
if ($method === 'GET' && $path === '/admin/users') {
    require_role('admin');
    json_out(200, fetch_users());
}

// ---- POST /admin/users ----
if ($method === 'POST' && $path === '/admin/users') {
    require_role('admin');
    $req      = body();
    $username = trim($req['username'] ?? '');
    $password = trim($req['password'] ?? '');
    $role     = trim($req['role'] ?? '');

    if ($username === '' || mb_strlen($username) > 64) {
        error_out(400, 'Username must be 1-64 characters');
    }
    if ($password === '' || mb_strlen($password) < 8) {
        error_out(400, 'Password must be at least 8 characters');
    }
    if (!in_array($role, VALID_ROLES, true)) {
        error_out(400, 'Role must be one of: admin, editor, viewer');
    }
    if (find_user($username) !== null) {
        error_out(409, 'User already exists');
    }

    $db = get_db();
    $db->prepare(
        'INSERT INTO users (username, password_hash, role, created_at) VALUES (?, ?, ?, ?)'
    )->execute([
        $username,
        password_hash($password, PASSWORD_BCRYPT),
        $role,
        now_ms(),
    ]);

    json_out(200, ['username' => $username, 'role' => $role, 'createdAt' => now_ms()]);
}

// ---- DELETE /admin/users/{username} ----
if ($method === 'DELETE' && isset($matches[5]) && $matches[5] !== '') {
    $session = require_role('admin');
    $targetUser = $matches[5];

    // Cannot delete self
    if ($targetUser === $session['username']) {
        error_out(400, 'Cannot delete your own account');
    }

    $target = find_user($targetUser);
    if ($target === null) {
        error_out(404, 'User not found');
    }

    // Cannot delete the last admin
    if ($target['role'] === 'admin' && count_role('admin') <= 1) {
        error_out(400, 'Cannot delete the last admin user');
    }

    $db = get_db();
    $db->prepare('DELETE FROM users WHERE username = ?')->execute([$targetUser]);
    json_out(200, ['status' => 'ok']);
}

// ---- 404 ----
error_out(404, 'Not found');
