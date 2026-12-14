<?php
require_once __DIR__ . '/../config/helpers.php';
init_api();

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    send_json(false, 'Método no permitido. Usa POST.', null, 405);
}

$input = read_json_body();
$correo = trim((string)($input['correo'] ?? ''));
$password = (string)($input['password'] ?? '');

if ($correo === '' || $password === '' || !filter_var($correo, FILTER_VALIDATE_EMAIL)) {
    send_json(false, 'Ingresa un correo válido y tu contraseña.', null, 400);
}

try {
    $pdo = get_db_connection();
    $stmt = $pdo->prepare(
        "SELECT id_usuario, nombre, correo, password, rol
         FROM usuarios
         WHERE LOWER(correo) = LOWER(?) AND activo = 1
         LIMIT 1"
    );
    $stmt->execute([$correo]);
    $user = $stmt->fetch();

    if (!$user) {
        send_json(false, 'Usuario o contraseña incorrectos.', null, 401);
    }

    $storedPass = (string)$user['password'];
    $valid = hash_equals($storedPass, $password) || password_verify($password, $storedPass);

    if (!$valid) {
        send_json(false, 'Usuario o contraseña incorrectos.', null, 401);
    }

    $token = bin2hex(random_bytes(32));

    $upd = $pdo->prepare("UPDATE usuarios SET api_token = ? WHERE id_usuario = ?");
    $upd->execute([$token, (int)$user['id_usuario']]);

    send_json(true, 'Inicio de sesión exitoso', [
        'id_usuario' => (int)$user['id_usuario'],
        'nombre'     => $user['nombre'],
        'correo'     => $user['correo'],
        'rol'        => $user['rol'],
        'token'      => $token,
    ]);
} catch (Throwable $e) {
    send_server_error('Error interno al iniciar sesión.', $e);
}
