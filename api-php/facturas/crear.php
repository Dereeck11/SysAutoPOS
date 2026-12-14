<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
$actor = require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$cliente         = trim((string)($input['cliente'] ?? ''));
$rtnRaw          = trim((string)($input['rtn'] ?? ''));
$telefono        = trim((string)($input['telefono'] ?? ''));
$tipoVenta       = strtoupper(trim((string)($input['tipo_venta'] ?? 'CONTADO')));
$metodoPago      = trim((string)($input['metodo_pago'] ?? 'Efectivo'));
$idVehiculo      = trim((string)($input['id_vehiculo'] ?? ''));
$serviciosDet    = trim((string)($input['servicios_detalle'] ?? ''));
$serviciosMonto  = (float)($input['servicios_monto'] ?? 0);
$porcentajePrima = (float)($input['porcentaje_prima'] ?? 100);
$plazoMeses      = (int)($input['plazo_meses'] ?? 0);

if ($cliente === '' || strlen($cliente) < 3 || $idVehiculo === '') {
    send_json(false, 'Ingresa nombre del cliente (mín. 3 letras) y selecciona un vehículo.', null, 400);
}

$rtn = $rtnRaw === '' ? '99999999999999' : preg_replace('/\D+/', '', $rtnRaw);
if (strlen($rtn) < 13 || strlen($rtn) > 14) {
    send_json(false, 'El RTN debe contener 13 o 14 dígitos (o déjalo vacío para Consumidor Final).', null, 400);
}

if ($telefono !== '') {
    $telDigitos = preg_replace('/\D+/', '', $telefono);
    if (strlen($telDigitos) < 8) {
        send_json(false, 'Si ingresas teléfono, debe tener al menos 8 dígitos.', null, 400);
    }
}

if ($serviciosMonto < 0) {
    send_json(false, 'El monto de servicios no puede ser negativo.', null, 400);
}
if ($serviciosDet === '') {
    $serviciosDet = 'Sin servicios';
}

if (!in_array($tipoVenta, ['CONTADO', 'FINANCIADO'], true)) {
    $tipoVenta = 'CONTADO';
}

$metodosPermitidos = ['Efectivo', 'Tarjeta', 'Transferencia', 'Cheque', 'Financiamiento'];
$metodoNorm = ucfirst(strtolower($metodoPago));
if (!in_array($metodoNorm, $metodosPermitidos, true)) {
    $metodoNorm = 'Efectivo';
}

if ($tipoVenta === 'FINANCIADO') {
    if ($porcentajePrima < 1 || $porcentajePrima > 99) {
        send_json(false, 'El porcentaje de prima debe estar entre 1% y 99%.', null, 400);
    }
    if ($plazoMeses < 1 || $plazoMeses > 120) {
        send_json(false, 'El plazo en meses debe estar entre 1 y 120.', null, 400);
    }
} else {
    $porcentajePrima = 100.0;
    $plazoMeses = 0;
}

try {
    $pdo = get_db_connection();
    $pdo->beginTransaction();

    $vStmt = $pdo->prepare("SELECT estado, precio FROM vehiculos WHERE id_vehiculo = ? FOR UPDATE");
    $vStmt->execute([$idVehiculo]);
    $veh = $vStmt->fetch();

    if (!$veh) {
        $pdo->rollBack();
        send_json(false, 'El vehículo seleccionado no existe.', null, 404);
    }
    if ($veh['estado'] === 'VENDIDO') {
        $pdo->rollBack();
        send_json(false, 'Este vehículo ya fue vendido anteriormente.', null, 409);
    }

    // Recálculo seguro en servidor usando el precio oficial en BD
    $precioVehiculo = (float)$veh['precio'];
    $base           = $precioVehiculo + $serviciosMonto;
    $isv            = round($base * 0.15, 2);
    $total          = round($base + $isv, 2);

    if ($tipoVenta === 'FINANCIADO') {
        $cobradoHoy      = round($total * ($porcentajePrima / 100.0), 2);
        $saldoFinanciado = round(max(0.0, $total - $cobradoHoy), 2);
        $tasaMensual     = (14.5 / 100.0) / 12.0;
        $factor          = pow(1.0 + $tasaMensual, $plazoMeses);
        $cuotaMensual    = round($saldoFinanciado * ($tasaMensual * $factor) / ($factor - 1.0), 2);
    } else {
        $cobradoHoy      = $total;
        $saldoFinanciado = 0.0;
        $cuotaMensual    = 0.0;
    }

    $nextNum = (int)$pdo->query(
        "SELECT COALESCE(MAX(CAST(SUBSTRING(numero_factura, 5) AS UNSIGNED)), 1045) + 1
         FROM facturas
         WHERE numero_factura LIKE 'FAC-%'"
    )->fetchColumn();
    $numeroFactura = sprintf('FAC-%06d', $nextNum);

    $idUsuario = (int)$actor['id_usuario'];
    $cajero    = (string)$actor['nombre'];

    // El trigger trg_after_insert_factura cambia el estado del vehículo a 'VENDIDO'
    $ins = $pdo->prepare(
        "INSERT INTO facturas
         (numero_factura, cliente, rtn, telefono, tipo_venta, metodo_pago, id_vehiculo,
          precio_vehiculo, servicios_detalle, servicios_monto, isv, total, porcentaje_prima,
          cobrado_hoy, saldo_financiado, plazo_meses, cuota_mensual, id_usuario, cajero)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([
        $numeroFactura, $cliente, $rtn, $telefono, $tipoVenta, $metodoNorm, $idVehiculo,
        $precioVehiculo, $serviciosDet, $serviciosMonto, $isv, $total, $porcentajePrima,
        $cobradoHoy, $saldoFinanciado, $plazoMeses, $cuotaMensual, $idUsuario, $cajero
    ]);

    $pdo->commit();

    $q = $pdo->prepare("SELECT * FROM vw_facturas_detalle WHERE numero_factura = ? LIMIT 1");
    $q->execute([$numeroFactura]);
    $row = $q->fetch();

    send_json(true, 'Factura emitida correctamente', cast_invoice($row));
} catch (Throwable $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    send_server_error('Error al crear factura.', $e);
}
