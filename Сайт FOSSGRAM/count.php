<?php
header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
header('Cache-Control: no-store, no-cache, must-revalidate, max-age=0');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

$file = __DIR__ . '/count.txt';

if (!file_exists($file)) {
    @file_put_contents($file, "0", LOCK_EX);
}

$fp = @fopen($file, 'c+');
if (!$fp) {
    http_response_code(500);
    echo json_encode(['error' => 'storage_unavailable']);
    exit;
}

try {
    if (!flock($fp, LOCK_EX)) {
        throw new RuntimeException('lock_failed');
    }

    $raw = stream_get_contents($fp);
    $count = intval(trim($raw === false ? '0' : $raw));
    if ($count < 0) $count = 0;

    if ($_SERVER['REQUEST_METHOD'] === 'POST') {
        $count++;
        ftruncate($fp, 0);
        rewind($fp);
        fwrite($fp, (string)$count);
        fflush($fp);
    }

    flock($fp, LOCK_UN);
    fclose($fp);

    echo json_encode(['count' => $count], JSON_UNESCAPED_UNICODE);
} catch (Throwable $e) {
    if (is_resource($fp)) {
        @flock($fp, LOCK_UN);
        @fclose($fp);
    }
    http_response_code(500);
    echo json_encode(['error' => 'internal_error']);
}
