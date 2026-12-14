<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();
require_auth(['ADMIN']);

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input    = read_json_body();
$nombre   = trim((string)($input['nombre'] ?? ''));
$correo   = trim((string)($input['correo'] ?? ''));
$password = (string)($input['password'] ?? '');
$rol      = strtoupper(trim((string)($input['rol'] ?? 'CAJERO')));
$activo   = isset($input['activo']) ? (int)(bool)$input['activo'] : 1;

if ($nombre === '' || strlen($nombre) < 3 || $correo === '' || !filter_var($correo, FILTER_VALIDATE_EMAIL) || strlen($password) < 4) {
    send_json(false, 'Completa nombre (mín. 3 letras), correo válido y contraseña (mín. 4 caracteres).', null, 400);
}

$rolesValidos = ['ADMIN', 'CAJERO', 'VENDEDOR'];
if (!in_array($rol, $rolesValidos, true)) {
    $rol = 'CAJERO';
}

try {
    $pdo = get_db_connection();

    $dup = $pdo->prepare("SELECT id_usuario FROM usuarios WHERE LOWER(correo) = LOWER(?) LIMIT 1");
    $dup->execute([$correo]);
    if ($dup->fetch()) {
        send_json(false, 'Ya existe un usuario registrado con ese correo.', null, 409);
    }

    $ins = $pdo->prepare(
        "INSERT INTO usuarios (nombre, correo, password, rol, activo)
         VALUES (?, ?, ?, ?, ?)"
    );
    $ins->execute([$nombre, $correo, $password, $rol, $activo]);
    $newId = (int)$pdo->lastInsertId();

    $q = $pdo->prepare("SELECT id_usuario, nombre, correo, rol, activo, creado_en FROM usuarios WHERE id_usuario = ? LIMIT 1");
    $q->execute([$newId]);
    $row = $q->fetch();

    send_json(true, 'Usuario registrado correctamente', [
        'id_usuario' => (int)$row['id_usuario'],
        'nombre'     => (string)$row['nombre'],
        'correo'     => (string)$row['correo'],
        'rol'        => (string)$row['rol'],
        'activo'     => (int)$row['activo'],
        'creado_en'  => (string)$row['creado_en'],
    ], 201);
} catch (Throwable $e) {
    send_server_error('Error al registrar usuario.', $e);
}
