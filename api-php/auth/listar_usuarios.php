<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    send_json(false, 'Método no permitido. Usa GET.', null, 405);
}

try {
    $pdo = get_db_connection();
    $rows = $pdo->query(
        "SELECT id_usuario, nombre, correo, rol, activo, creado_en
         FROM usuarios
         ORDER BY id_usuario DESC"
    )->fetchAll();

    $data = array_map(static function ($r) {
        return [
            'id_usuario' => (int)$r['id_usuario'],
            'nombre'     => (string)$r['nombre'],
            'correo'     => (string)$r['correo'],
            'rol'        => (string)$r['rol'],
            'activo'     => (int)$r['activo'],
            'creado_en'  => (string)$r['creado_en'],
        ];
    }, $rows);

    send_json(true, 'OK', $data);
} catch (Throwable $e) {
    send_server_error('Error al listar usuarios.', $e);
}
