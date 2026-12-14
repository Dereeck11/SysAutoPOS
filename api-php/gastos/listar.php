<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query("SELECT * FROM vw_gastos_detalle");
    $rows = array_map('cast_expense', $stmt->fetchAll());
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar gastos.', $e);
}
