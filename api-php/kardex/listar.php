<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query(
        "SELECT k.*, CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo, v.estado AS estado_actual
         FROM kardex_movimientos k
         INNER JOIN vehiculos v ON v.id_vehiculo = k.id_vehiculo
         ORDER BY k.fecha DESC"
    );
    $rows = $stmt->fetchAll();
    foreach ($rows as &$r) {
        $r['id_movimiento'] = (int)$r['id_movimiento'];
        $r['cantidad']      = (int)$r['cantidad'];
        $r['afecta_kardex'] = (int)$r['afecta_kardex'];
    }
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar Kardex.', $e);
}
