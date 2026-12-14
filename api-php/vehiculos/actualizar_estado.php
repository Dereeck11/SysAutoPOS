<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$idVehiculo = trim((string)($input['id_vehiculo'] ?? ''));
$estado = strtoupper(trim((string)($input['estado'] ?? '')));
$permitidos = ['DISPONIBLE', 'TALLER', 'RESERVADO', 'VENDIDO'];

if ($idVehiculo === '' || !in_array($estado, $permitidos, true)) {
    send_json(false, 'Datos inválidos para actualizar estado.', null, 400);
}

try {
    $pdo = get_db_connection();
    $chk = $pdo->prepare("SELECT id_vehiculo FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $chk->execute([$idVehiculo]);
    if (!$chk->fetch()) {
        send_json(false, 'Vehículo no encontrado.', null, 404);
    }

    $stmt = $pdo->prepare("UPDATE vehiculos SET estado = ? WHERE id_vehiculo = ?");
    $stmt->execute([$estado, $idVehiculo]);

    $q = $pdo->prepare("SELECT * FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $q->execute([$idVehiculo]);
    $row = $q->fetch();

    send_json(true, 'Estado actualizado', cast_vehicle($row));
} catch (Throwable $e) {
    send_server_error('Error al actualizar estado del vehículo.', $e);
}
