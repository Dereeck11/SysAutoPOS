<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
$actor = require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$vin       = strtoupper(trim((string)($input['vin'] ?? '')));
$placa     = strtoupper(trim((string)($input['placa'] ?? '')));
$marca     = trim((string)($input['marca'] ?? ''));
$modelo    = trim((string)($input['modelo'] ?? ''));
$anio      = (int)($input['anio'] ?? 0);
$version   = trim((string)($input['version'] ?? ''));
$categoria = trim((string)($input['categoria'] ?? 'Sedán'));
$color     = trim((string)($input['color'] ?? ''));
$millaje   = (int)($input['millaje'] ?? 0);
$transm    = trim((string)($input['transmision'] ?? 'Automática'));
$combust   = trim((string)($input['combustible'] ?? 'Gasolina'));
$condicion = normalize_vehicle_condition((string)($input['condicion'] ?? 'Seminuevo'));
$condMec   = trim((string)($input['condicion_mecanica'] ?? 'Excelente'));
$condEst   = trim((string)($input['condicion_estetica'] ?? 'Excelente'));
$precio    = (float)($input['precio'] ?? 0);
$costo     = (float)($input['costo_compra'] ?? 0);
$estado    = strtoupper(trim((string)($input['estado'] ?? 'DISPONIBLE')));
$afectaKdx = isset($input['afecta_kardex']) ? (int)(bool)$input['afecta_kardex'] : 1;
$vencMat   = !empty($input['vencimiento_matricula']) ? trim((string)$input['vencimiento_matricula']) : null;
$proxMant  = !empty($input['proximo_mantenimiento']) ? trim((string)$input['proximo_mantenimiento']) : null;
$usuario   = (string)$actor['nombre'];

$maxAnio = (int)date('Y') + 1;
if (strlen($vin) < 5 || strlen($vin) > 30) {
    send_json(false, 'Ingresa un VIN/Chasis válido (entre 5 y 30 caracteres).', null, 400);
}
if ($marca === '' || $modelo === '' || $color === '') {
    send_json(false, 'Completa marca, modelo y color del vehículo.', null, 400);
}
if ($anio < 1980 || $anio > $maxAnio) {
    send_json(false, "El año debe estar entre 1980 y $maxAnio.", null, 400);
}
if ($precio <= 0 || $costo < 0 || $millaje < 0) {
    send_json(false, 'Precio debe ser mayor a 0; costo y millaje no pueden ser negativos.', null, 400);
}

$categoriasValidas = ['Sedán', 'SUV', 'Pick-up', 'Hatchback', 'Deportivo', 'Otro'];
if (!in_array($categoria, $categoriasValidas, true)) {
    $catMap = [
        'SEDAN' => 'Sedán', 'SEDÁN' => 'Sedán',
        'SUV' => 'SUV',
        'PICK-UP' => 'Pick-up', 'PICKUP' => 'Pick-up',
        'HATCHBACK' => 'Hatchback',
        'DEPORTIVO' => 'Deportivo',
    ];
    $categoria = $catMap[strtoupper($categoria)] ?? 'Otro';
}

$estadosValidos = ['DISPONIBLE', 'TALLER', 'RESERVADO', 'VENDIDO'];
if (!in_array($estado, $estadosValidos, true)) {
    $estado = 'DISPONIBLE';
}

try {
    $pdo = get_db_connection();

    $dupVin = $pdo->prepare("SELECT id_vehiculo FROM vehiculos WHERE UPPER(vin) = ? LIMIT 1");
    $dupVin->execute([$vin]);
    if ($dupVin->fetch()) {
        send_json(false, 'Ya existe un vehículo registrado con ese VIN/Chasis.', null, 409);
    }

    $pdo->beginTransaction();

    $nextNum = (int)$pdo->query(
        "SELECT COALESCE(MAX(CAST(SUBSTRING(id_vehiculo, 5) AS UNSIGNED)), 0) + 1
         FROM vehiculos
         WHERE id_vehiculo LIKE 'VEH-%'"
    )->fetchColumn();
    $idVehiculo = sprintf('VEH-%03d', $nextNum);

    $ins = $pdo->prepare(
        "INSERT INTO vehiculos
         (id_vehiculo, vin, placa, marca, modelo, anio, version, categoria, color, millaje,
          transmision, combustible, condicion, condicion_mecanica, condicion_estetica,
          precio, costo_compra, estado, afecta_kardex, vencimiento_matricula, proximo_mantenimiento)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([
        $idVehiculo, $vin, $placa, $marca, $modelo, $anio, $version, $categoria, $color, $millaje,
        $transm, $combust, $condicion, $condMec, $condEst,
        $precio, $costo, $estado, $afectaKdx, $vencMat, $proxMant
    ]);

    if ($afectaKdx === 1) {
        $kdx = $pdo->prepare(
            "INSERT INTO kardex_movimientos (id_vehiculo, tipo_movimiento, cantidad, afecta_kardex, motivo, usuario)
             VALUES (?, 'ENTRADA', 1, 1, 'Registro de nuevo vehículo al inventario', ?)"
        );
        $kdx->execute([$idVehiculo, $usuario]);
    }

    $pdo->commit();

    $q = $pdo->prepare("SELECT * FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $q->execute([$idVehiculo]);
    $row = $q->fetch();

    send_json(true, 'Vehículo registrado correctamente', cast_vehicle($row), 201);
} catch (Throwable $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    send_server_error('Error al registrar vehículo.', $e);
}
