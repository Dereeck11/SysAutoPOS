<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
$actor = require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$idVehiculo = trim((string)($input['id_vehiculo'] ?? ''));
$tipo       = strtoupper(trim((string)($input['tipo_movimiento'] ?? 'AJUSTE_POS')));
$cantidad   = (int)($input['cantidad'] ?? 1);
$afecta     = isset($input['afecta_kardex']) ? (int)(bool)$input['afecta_kardex'] : 1;
$motivo     = trim((string)($input['motivo'] ?? ''));
$usuario    = (string)$actor['nombre'];

$tiposValidos = ['ENTRADA', 'SALIDA', 'AJUSTE_POS', 'AJUSTE_NEG'];
if ($idVehiculo === '' || strlen($motivo) < 3 || $cantidad <= 0 || $cantidad > 100 || !in_array($tipo, $tiposValidos, true)) {
    send_json(false, 'Datos inválidos para movimiento de Kardex (motivo mín. 3 letras, cantidad 1-100).', null, 400);
}

try {
    $pdo = get_db_connection();

    $chk = $pdo->prepare("SELECT id_vehiculo FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $chk->execute([$idVehiculo]);
    if (!$chk->fetch()) {
        send_json(false, 'Vehículo no encontrado.', null, 404);
    }

    $ins = $pdo->prepare(
        "INSERT INTO kardex_movimientos (id_vehiculo, tipo_movimiento, cantidad, afecta_kardex, motivo, usuario)
         VALUES (?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([$idVehiculo, $tipo, $cantidad, $afecta, $motivo, $usuario]);

    send_json(true, 'Movimiento de Kardex registrado', [
        'id_movimiento'   => (int)$pdo->lastInsertId(),
        'id_vehiculo'     => $idVehiculo,
        'tipo_movimiento' => $tipo,
        'cantidad'        => $cantidad,
        'afecta_kardex'   => $afecta,
        'motivo'          => $motivo,
        'usuario'         => $usuario,
    ], 201);
} catch (Throwable $e) {
    send_server_error('Error al registrar movimiento de Kardex.', $e);
}
