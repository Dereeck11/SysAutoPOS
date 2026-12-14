<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

$idVehiculo = trim((string)($_GET['id_vehiculo'] ?? ''));

try {
    $pdo = get_db_connection();
    if ($idVehiculo !== '') {
        $stmt = $pdo->prepare(
            "SELECT e.*, CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo
             FROM expediente_documentos e
             INNER JOIN vehiculos v ON v.id_vehiculo = e.id_vehiculo
             WHERE e.id_vehiculo = ?
             ORDER BY e.fecha_subida DESC"
        );
        $stmt->execute([$idVehiculo]);
    } else {
        $stmt = $pdo->query(
            "SELECT e.*, CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo
             FROM expediente_documentos e
             INNER JOIN vehiculos v ON v.id_vehiculo = e.id_vehiculo
             ORDER BY e.fecha_subida DESC"
        );
    }

    $rows = $stmt->fetchAll();
    foreach ($rows as &$r) {
        $r['id_documento'] = (int)$r['id_documento'];
    }
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar expediente digital.', $e);
}
