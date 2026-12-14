<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN', 'CAJERO', 'VENDEDOR']);

try {
    $pdo = get_db_connection();
    $stmt = $pdo->query(
        "SELECT c.*, CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo, v.marca, v.modelo, v.anio
         FROM cotizaciones c
         INNER JOIN vehiculos v ON v.id_vehiculo = c.id_vehiculo
         ORDER BY c.fecha DESC"
    );
    $rows = $stmt->fetchAll();
    foreach ($rows as &$r) {
        $r['id_cotizacion']    = (int)$r['id_cotizacion'];
        $r['anio']             = (int)$r['anio'];
        $r['precio']           = (float)$r['precio'];
        $r['prima']            = (float)$r['prima'];
        $r['porcentaje_prima'] = (float)$r['porcentaje_prima'];
        $r['plazo_meses']      = (int)$r['plazo_meses'];
        $r['tasa_anual']       = (float)$r['tasa_anual'];
        $r['monto_financiar']  = (float)$r['monto_financiar'];
        $r['cuota_mensual']    = (float)$r['cuota_mensual'];
        $r['total_intereses']  = (float)$r['total_intereses'];
        $r['total_pagar']      = (float)$r['total_pagar'];
    }
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al listar cotizaciones.', $e);
}
