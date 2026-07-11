<?php
declare(strict_types=1);

// ---------------------------------------------------------------------------
// Poll serialization helpers.
//
// Extracted from index.php so the pure row → wire-format mapping can be unit
// tested without booting the front controller (which requires config.php and
// a live database). index.php includes this file; tests include it directly.
// ---------------------------------------------------------------------------

if (!function_exists('now_ms')) {
    function now_ms(): int {
        return (int) round(microtime(true) * 1000);
    }
}

/**
 * Maps a raw `polls` row plus its already-serialized translations into the
 * camelCase wire format the API returns. The `status` and `expiresAt` fields
 * are derived on read so they are always current.
 */
function build_poll(array $row, array $translations): array {
    $expiresAt = (int) $row['scheduled_at'] + (int) $row['duration'] * 3_600_000;
    $now       = now_ms();
    if ($now < (int) $row['scheduled_at']) {
        $status = 'scheduled';
    } elseif ($now < $expiresAt) {
        $status = 'active';
    } else {
        $status = 'finished';
    }
    return [
        'id'             => $row['id'],
        'translations'   => $translations,
        'duration'       => (int) $row['duration'],
        'scheduledAt'    => (int) $row['scheduled_at'],
        'expiresAt'      => $expiresAt,
        'status'         => $status,
        'multipleChoice' => (bool) $row['multiple_choice'],
        'allowOther'     => (bool) ($row['allow_other'] ?? false),
        'createdBy'      => $row['created_by'] ?? null,
        'appId'          => $row['app_id'] ?? null,
    ];
}
