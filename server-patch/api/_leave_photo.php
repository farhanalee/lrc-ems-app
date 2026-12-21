<?php
/**
 * LRC EMS - employee photo for leave entries (used by the mobile app's leave cards).
 *
 * Put this file in the portal's api/ folder (next to leaves_recent.php) and, in
 * api/leaves_recent.php, api/leave_search.php and api/notify.php, add a "photo" value
 * to every leave you send:
 *
 *     require_once __DIR__ . '/_leave_photo.php';
 *     ...
 *     $row['photo'] = lrc_leave_photo($pdo, $row['name']);      // use your PDO variable ($pdo / $dbh / $db)
 *
 * In leave_search.php also add it to the "profile" object.
 * The app works without this too: it then shows initials (and staff with the Employees
 * permission still see photos, found through api/employees.php).
 */

// Folder (inside the portal) where employee photos are saved, used when the database keeps only a file name.
if (!defined('LRC_PHOTO_DIR')) define('LRC_PHOTO_DIR', 'uploads/');

function lrc_leave_photo_key($s) {
    return trim(preg_replace('/[^a-z0-9]+/', ' ', strtolower((string)$s)));
}

/** Absolute photo URL for an employee name, or '' when there is no photo. */
function lrc_leave_photo(PDO $db, $name) {
    static $map = null;
    if ($map === null) {
        $map = [];
        try {
            $cols = [];
            foreach ($db->query('SHOW COLUMNS FROM tblemployees') as $c) $cols[strtolower($c['Field'])] = $c['Field'];
            $photoCol = null;
            foreach (['photo', 'passport_photo', 'emp_photo', 'image', 'picture', 'profile_pic', 'photo_path'] as $p) {
                if (isset($cols[$p])) { $photoCol = $cols[$p]; break; }
            }
            if ($photoCol) {
                foreach ($db->query('SELECT * FROM tblemployees') as $r) {
                    $file = trim((string)($r[$photoCol] ?? ''));
                    if ($file === '') continue;
                    $names = [];
                    if (isset($cols['firstname'])) $names[] = trim(($r[$cols['firstname']] ?? '') . ' ' . ($r[$cols['lastname'] ?? 'LastName'] ?? ''));
                    foreach (['name', 'empname', 'emp_name', 'full_name', 'fullname'] as $n) if (isset($cols[$n])) $names[] = $r[$cols[$n]];
                    foreach ($names as $n) { $k = lrc_leave_photo_key($n); if ($k !== '' && !isset($map[$k])) $map[$k] = $file; }
                }
            }
        } catch (Throwable $e) { /* no photo column - app shows initials */ }
    }
    $file = $map[lrc_leave_photo_key($name)] ?? '';
    if ($file === '') return '';
    if (preg_match('~^https?://~i', $file)) return $file;
    $https = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off');
    $base = ($https ? 'https://' : 'http://') . ($_SERVER['HTTP_HOST'] ?? 'ems.lrcpk.com') . '/';
    $path = ltrim(str_replace('\\', '/', $file), '/');
    if (strpos($path, '/') === false) $path = rtrim(LRC_PHOTO_DIR, '/') . '/' . $path;
    return $base . $path;
}
