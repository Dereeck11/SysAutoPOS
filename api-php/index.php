<?php
require_once __DIR__ . '/config/helpers.php';
init_api();

try {
    $pdo = get_db_connection();
    $count = (int)$pdo->query("SELECT COUNT(*) FROM vehiculos")->fetchColumn();
    send_json(true, 'SysAutoPOS API PHP activa y conectada a sysautopos_db', [
        'estado' => 'OK',
        'vehiculos_registrados' => $count,
    ]);
} catch (Throwable $e) {
    send_server_error('Error de conexión con la base de datos.', $e);
}
