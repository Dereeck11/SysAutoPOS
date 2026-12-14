<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query("SELECT * FROM vw_catalogo_publico");
    $rows = array_map('cast_vehicle', $stmt->fetchAll());
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al cargar catálogo público.', $e);
}
