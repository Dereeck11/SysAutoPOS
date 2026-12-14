<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();

// Permite comparar por ?ids=VEH-001,VEH-002 o por ?categoria=Sedán (sin exponer costos internos)
$idsParam  = trim((string)($_GET['ids'] ?? ''));
$categoria = trim((string)($_GET['categoria'] ?? ''));

try {
    $pdo = get_db_connection();

    if ($idsParam !== '') {
        $ids = array_values(array_filter(array_map('trim', explode(',', $idsParam))));
        if (empty($ids) || count($ids) > 10) {
            send_json(false, 'Proporciona entre 1 y 10 vehículos válidos para comparar.', null, 400);
        }
        $placeholders = implode(',', array_fill(0, count($ids), '?'));
        $stmt = $pdo->prepare("SELECT * FROM vw_catalogo_publico WHERE id_vehiculo IN ($placeholders) ORDER BY precio ASC");
        $stmt->execute($ids);
    } elseif ($categoria !== '') {
        $stmt = $pdo->prepare(
            "SELECT * FROM vw_catalogo_publico WHERE LOWER(categoria) = LOWER(?) ORDER BY precio ASC"
        );
        $stmt->execute([$categoria]);
    } else {
        $stmt = $pdo->query("SELECT * FROM vw_catalogo_publico ORDER BY categoria ASC, precio ASC");
    }

    $rows = array_map('cast_vehicle', $stmt->fetchAll());
    send_json(true, 'OK', $rows);
} catch (Throwable $e) {
    send_server_error('Error al comparar vehículos.', $e);
}
