<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
$actor = require_auth(['ADMIN']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input     = read_json_body();
$idUsuario = (int)($input['id_usuario'] ?? 0);

if ($idUsuario <= 0) {
    send_json(false, 'ID de usuario inválido.', null, 400);
}
if ($idUsuario === (int)$actor['id_usuario']) {
    send_json(false, 'No puedes eliminar tu propio usuario en sesión.', null, 400);
}

try {
    $pdo = get_db_connection();

    $q = $pdo->prepare("SELECT id_usuario, nombre, correo, rol FROM usuarios WHERE id_usuario = ? LIMIT 1");
    $q->execute([$idUsuario]);
    $user = $q->fetch();

    if (!$user) {
        send_json(false, 'El usuario no existe.', null, 404);
    }

    if (strtoupper((string)$user['rol']) === 'ADMIN') {
        $adminCount = (int)$pdo->query(
            "SELECT COUNT(*) FROM usuarios WHERE rol = 'ADMIN' AND activo = 1"
        )->fetchColumn();
        if ($adminCount <= 1) {
            send_json(false, 'No se puede eliminar el único administrador activo del sistema.', null, 400);
        }
    }

    $del = $pdo->prepare("DELETE FROM usuarios WHERE id_usuario = ?");
    $del->execute([$idUsuario]);

    send_json(true, 'Usuario eliminado correctamente', [
        'id_usuario' => $idUsuario,
        'correo'     => (string)$user['correo'],
    ]);
} catch (Throwable $e) {
    send_server_error('Error al eliminar usuario.', $e);
}
