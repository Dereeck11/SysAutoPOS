<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$idVehiculo    = trim((string)($input['id_vehiculo'] ?? ''));
$numeroFactura = !empty($input['numero_factura']) ? trim((string)$input['numero_factura']) : null;
$tipoDoc       = strtoupper(trim((string)($input['tipo_documento'] ?? 'OTRO')));
$nombreArchivo = basename(trim((string)($input['nombre_archivo'] ?? '')));
$observaciones = trim((string)($input['observaciones'] ?? ''));

$tiposValidos = ['BOLETA_REVISION', 'RTN', 'IDENTIDAD', 'CONTRATO_COMPRAVENTA', 'TRASPASO', 'OTRO'];
if (!in_array($tipoDoc, $tiposValidos, true)) {
    $tipoDoc = 'OTRO';
}
if ($idVehiculo === '' || $nombreArchivo === '' || strpos($nombreArchivo, '..') !== false) {
    send_json(false, 'Faltan datos válidos del vehículo o nombre de archivo.', null, 400);
}

$safeVeh = preg_replace('/[^A-Za-z0-9_\-]/', '', $idVehiculo);
$rutaArchivo = "/expedientes/$safeVeh/$nombreArchivo";

try {
    $pdo = get_db_connection();

    $chk = $pdo->prepare("SELECT id_vehiculo FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $chk->execute([$idVehiculo]);
    if (!$chk->fetch()) {
        send_json(false, 'Vehículo no encontrado.', null, 404);
    }

    $ins = $pdo->prepare(
        "INSERT INTO expediente_documentos (id_vehiculo, numero_factura, tipo_documento, nombre_archivo, ruta_archivo, observaciones)
         VALUES (?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([$idVehiculo, $numeroFactura, $tipoDoc, $nombreArchivo, $rutaArchivo, $observaciones]);

    send_json(true, 'Documento agregado al expediente digital', [
        'id_documento'   => (int)$pdo->lastInsertId(),
        'id_vehiculo'    => $idVehiculo,
        'numero_factura' => $numeroFactura,
        'tipo_documento' => $tipoDoc,
        'nombre_archivo' => $nombreArchivo,
        'ruta_archivo'   => $rutaArchivo,
    ], 201);
} catch (Throwable $e) {
    send_server_error('Error al registrar documento en expediente.', $e);
}
