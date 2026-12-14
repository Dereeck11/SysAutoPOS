<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

try {
    $pdo = get_db_connection();

    $porMarca = $pdo->query(
        "SELECT v.marca, COUNT(*) AS unidades_vendidas, SUM(f.total) AS monto_total
         FROM facturas f
         INNER JOIN vehiculos v ON v.id_vehiculo = f.id_vehiculo
         GROUP BY v.marca
         ORDER BY monto_total DESC"
    )->fetchAll();

    $porTermino = $pdo->query(
        "SELECT tipo_venta, metodo_pago, COUNT(*) AS cantidad, SUM(total) AS monto_total
         FROM facturas
         GROUP BY tipo_venta, metodo_pago
         ORDER BY monto_total DESC"
    )->fetchAll();

    $clientesFrecuentes = $pdo->query(
        "SELECT cliente, rtn, COUNT(*) AS compras, SUM(total) AS total_comprado
         FROM facturas
         GROUP BY cliente, rtn
         ORDER BY compras DESC, total_comprado DESC
         LIMIT 10"
    )->fetchAll();

    $margenPorVehiculo = $pdo->query(
        "SELECT id_vehiculo, marca, modelo, CONCAT(marca, ' ', modelo, ' ', anio) AS vehiculo, estado,
                costo_compra, gastos_reacondicionamiento,
                (costo_compra + gastos_reacondicionamiento) AS costo_real,
                precio,
                (precio - (costo_compra + gastos_reacondicionamiento)) AS margen_estimado
         FROM vehiculos
         ORDER BY margen_estimado DESC"
    )->fetchAll();

    send_json(true, 'OK', [
        'ventas_por_marca'     => $porMarca,
        'facturas_por_termino' => $porTermino,
        'clientes_frecuentes'  => $clientesFrecuentes,
        'margen_vehiculos'     => $margenPorVehiculo,
    ]);
} catch (Throwable $e) {
    send_server_error('Error al generar reportes.', $e);
}
