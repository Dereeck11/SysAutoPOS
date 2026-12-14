<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query(
        "SELECT a.*, CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo, v.marca, v.modelo, v.placa, v.estado AS estado_vehiculo
         FROM alertas_lote a
         INNER JOIN vehiculos v ON v.id_vehiculo = a.id_vehiculo
         ORDER BY FIELD(a.estado, 'ACTIVA', 'ATENDIDA'), a.fecha_vencimiento ASC"
    );
    $rows = $stmt->fetchAll();
    foreach ($rows as &$r) {
        $r['id_alerta'] = (int)$r['id_alerta'];
    }
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar alertas.', $e);
}
