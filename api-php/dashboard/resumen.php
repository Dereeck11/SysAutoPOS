<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

try {
    $pdo = get_db_connection();
    $row = $pdo->query("SELECT * FROM vw_dashboard_resumen LIMIT 1")->fetch();

    if (!$row) {
        $row = [
            'ventas_dia'        => 0.0,
            'ingresos_caja'     => 0.0,
            'gastos_taller'     => 0.0,
            'flujo_neto'        => 0.0,
            'facturas_emitidas' => 0,
            'unidades_stock'    => 0,
            'unidades_taller'   => 0,
            'valor_inventario'  => 0.0,
        ];
    } else {
        $row['ventas_dia']        = (float)$row['ventas_dia'];
        $row['ingresos_caja']     = (float)$row['ingresos_caja'];
        $row['gastos_taller']     = (float)$row['gastos_taller'];
        $row['flujo_neto']        = (float)$row['flujo_neto'];
        $row['facturas_emitidas'] = (int)$row['facturas_emitidas'];
        $row['unidades_stock']    = (int)$row['unidades_stock'];
        $row['unidades_taller']   = (int)$row['unidades_taller'];
        $row['valor_inventario']  = (float)$row['valor_inventario'];
    }

    send_json(true, 'OK', $row);
} catch (Throwable $e) {
    send_server_error('Error al obtener resumen del día.', $e);
}
