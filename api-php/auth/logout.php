<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$token = get_bearer_token();
if ($token) {
    try {
        $pdo = get_db_connection();
        $stmt = $pdo->prepare("UPDATE usuarios SET api_token = NULL WHERE api_token = ?");
        $stmt->execute([$token]);
    } catch (Throwable $e) {
        send_server_error('Error al cerrar sesión.', $e);
    }
}

send_json(true, 'Sesión cerrada correctamente', null);
