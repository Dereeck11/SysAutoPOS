<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$idVehiculo  = trim((string)($input['id_vehiculo'] ?? ''));
$categoria   = normalize_expense_category((string)($input['categoria'] ?? 'Mecánica'));
$descripcion = trim((string)($input['descripcion'] ?? ''));
$proveedor   = trim((string)($input['proveedor'] ?? ''));
$monto       = (float)($input['monto'] ?? 0);

if ($idVehiculo === '' || strlen($descripcion) < 3 || strlen($proveedor) < 2 || $monto <= 0) {
    send_json(false, 'Completa vehículo, descripción, proveedor y monto mayor a 0.', null, 400);
}

try {
    $pdo = get_db_connection();
    $pdo->beginTransaction();

    $chk = $pdo->prepare("SELECT id_vehiculo FROM vehiculos WHERE id_vehiculo = ? LIMIT 1");
    $chk->execute([$idVehiculo]);
    if (!$chk->fetch()) {
        $pdo->rollBack();
        send_json(false, 'Vehículo no encontrado.', null, 404);
    }

    $nextNum = (int)$pdo->query(
        "SELECT COALESCE(MAX(CAST(SUBSTRING(id_gasto, 5) AS UNSIGNED)), 2010) + 1
         FROM gastos_reacondicionamiento
         WHERE id_gasto LIKE 'GST-%'"
    )->fetchColumn();
    $idGasto = 'GST-' . $nextNum;

    // El trigger trg_after_insert_gasto actualiza vehiculos.gastos_reacondicionamiento automáticamente
    $ins = $pdo->prepare(
        "INSERT INTO gastos_reacondicionamiento (id_gasto, id_vehiculo, categoria, descripcion, proveedor, monto)
         VALUES (?, ?, ?, ?, ?, ?)"
    );
    $ins->execute([$idGasto, $idVehiculo, $categoria, $descripcion, $proveedor, $monto]);

    $pdo->commit();

    $q = $pdo->prepare("SELECT * FROM vw_gastos_detalle WHERE id_gasto = ? LIMIT 1");
    $q->execute([$idGasto]);
    $row = $q->fetch();

    send_json(true, 'Gasto registrado correctamente', cast_expense($row));
} catch (Throwable $e) {
    if (isset($pdo) && $pdo->inTransaction()) {
        $pdo->rollBack();
    }
    send_server_error('Error al registrar gasto.', $e);
}
