<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$idVehiculo      = trim((string)($input['id_vehiculo'] ?? ''));
$porcentajePrima = (float)($input['porcentaje_prima'] ?? 20.0);
$plazoMeses      = (int)($input['plazo_meses'] ?? 0);
$tasaAnual       = (float)($input['tasa_anual'] ?? 14.5);
$clienteNombre   = trim((string)($input['cliente_nombre'] ?? ''));
$clienteTelefono = trim((string)($input['cliente_telefono'] ?? ''));

$telDigitos = preg_replace('/\D+/', '', $clienteTelefono);
if ($idVehiculo === '' || strlen($clienteNombre) < 3 || strlen($telDigitos) < 8) {
    send_json(false, 'Ingresa vehículo, nombre completo (mín. 3 letras) y teléfono válido (mín. 8 dígitos).', null, 400);
}
if ($porcentajePrima < 0 || $porcentajePrima > 100 || $plazoMeses < 0 || $plazoMeses > 120 || $tasaAnual < 0 || $tasaAnual > 60) {
    send_json(false, 'Parámetros de financiamiento fuera de rango válido.', null, 400);
}

try {
    $pdo = get_db_connection();

    $chk = $pdo->prepare("SELECT CONCAT(marca, ' ', modelo, ' ', anio) AS nombre, precio FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $chk->execute([$idVehiculo]);
    $veh = $chk->fetch();
    if (!$veh) {
        send_json(false, 'Vehículo no encontrado.', null, 404);
    }

    // Recálculo seguro en servidor usando el precio real del vehículo
    $precio = (float)$veh['precio'];
    if ($plazoMeses === 0) {
        $porcentajePrima = 100.0;
        $prima           = $precio;
        $tasaAnual       = 0.0;
        $montoFinanciar  = 0.0;
        $cuotaMensual    = 0.0;
        $totalIntereses  = 0.0;
        $totalPagar      = $precio;
    } else {
        $prima          = round($precio * ($porcentajePrima / 100.0), 2);
        $montoFinanciar = round(max(0.0, $precio - $prima), 2);
        $tasaMensual    = ($tasaAnual / 100.0) / 12.0;
        if ($montoFinanciar <= 0.0) {
            $cuotaMensual = 0.0;
        } elseif ($tasaMensual <= 0.0) {
            $cuotaMensual = round($montoFinanciar / $plazoMeses, 2);
        } else {
            $factor = pow(1.0 + $tasaMensual, $plazoMeses);
            $cuotaMensual = round($montoFinanciar * ($tasaMensual * $factor) / ($factor - 1.0), 2);
        }
        $totalCuotas    = round($cuotaMensual * $plazoMeses, 2);
        $totalIntereses = round(max(0.0, $totalCuotas - $montoFinanciar), 2);
        $totalPagar     = round($prima + $totalCuotas, 2);
    }

    $ins = $pdo->prepare(
        "INSERT INTO cotizaciones
         (id_vehiculo, precio, prima, porcentaje_prima, plazo_meses, tasa_anual,
          monto_financiar, cuota_mensual, total_intereses, total_pagar,
          cliente_nombre, cliente_telefono)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([
        $idVehiculo, $precio, $prima, $porcentajePrima, $plazoMeses, $tasaAnual,
        $montoFinanciar, $cuotaMensual, $totalIntereses, $totalPagar,
        $clienteNombre, $clienteTelefono
    ]);

    send_json(true, 'Solicitud de pre-aprobación registrada', [
        'id_vehiculo'      => $idVehiculo,
        'vehiculo'         => (string)$veh['nombre'],
        'precio'           => $precio,
        'prima'            => $prima,
        'porcentaje_prima' => $porcentajePrima,
        'plazo_meses'      => $plazoMeses,
        'tasa_anual'       => $tasaAnual,
        'monto_financiar'  => $montoFinanciar,
        'cuota_mensual'    => $cuotaMensual,
        'total_intereses'  => $totalIntereses,
        'total_pagar'      => $totalPagar,
        'cliente_nombre'   => $clienteNombre,
        'cliente_telefono' => $clienteTelefono,
    ]);
} catch (Throwable $e) {
    send_server_error('Error al guardar cotización.', $e);
}
