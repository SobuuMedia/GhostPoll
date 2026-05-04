<?php
// ---------------------------------------------------------------------------
// GhostPoll – PHP server configuration template
//
// Copy this file to config.php and fill in your values.
// config.php is git-ignored — it stays on your server only.
// ---------------------------------------------------------------------------

// MySQL connection (provided by your shared hosting control panel)
define('DB_HOST', 'your-db-host');          // e.g. 'localhost' or 'db.hosting-provider.io'
define('DB_NAME', 'your_database_name');
define('DB_USER', 'your_database_user');
define('DB_PASS', 'your_database_password');
define('DB_CHARSET', 'utf8mb4');

// Admin credentials for the dashboard login
define('ADMIN_USERNAME', 'admin');
define('ADMIN_PASSWORD', 'change-this-to-a-strong-password');
// On first run the admin user is seeded from the values above.
// After that, user accounts are managed through the admin UI.

// CORS: set to your dashboard URL in production, or null to allow any origin (dev only).
// Example: define('ALLOWED_ORIGIN', 'https://your-dashboard.netlify.app');
define('ALLOWED_ORIGIN', null);
