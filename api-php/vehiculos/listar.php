<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query("SELECT * FROM vehiculos ORDER BY id_vehiculo ASC");
    $rows = array_map('cast_vehicle', $stmt->fetchAll());
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar inventario.', $e);
}
