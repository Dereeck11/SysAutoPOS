<?php
require_once __DIR__ . '/database.php';

/**
 * Configura encabezados JSON + CORS para peticiones desde Android/Emulador/Postman.
 */
function init_api(): void {
    header('Content-Type: application/json; charset=utf-8');
    header('X-Content-Type-Options: nosniff');
    header('Access-Control-Allow-Origin: *');
    header('Access-Control-Allow-Methods: GET, POST, OPTIONS');
    header('Access-Control-Allow-Headers: Content-Type, Authorization, Accept');

    if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
        http_response_code(200);
        exit;
    }
}

/**
 * Lee el cuerpo JSON enviado por Retrofit/OkHttp.
 */
function read_json_body(): array {
    $raw = file_get_contents('php://input');
    if (!$raw) {
        return [];
    }
    $decoded = json_decode($raw, true);
    return is_array($decoded) ? $decoded : [];
}

/**
 * Envía una respuesta estándar { "success": bool, "message": string, "data": mixed }.
 */
function send_json(bool $success, string $message, $data = null, int $statusCode = 200): void {
    http_response_code($statusCode);
    echo json_encode([
        'success' => $success,
        'message' => $message,
        'data'    => $data,
    ], JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES);
    exit;
}

/**
 * Registra el detalle interno en el log del servidor sin exponerlo al cliente.
 */
function send_server_error(string $publicMessage, Throwable $e): void {
    error_log('[SysAutoPOS API] ' . $publicMessage . ' :: ' . $e->getMessage());
    send_json(false, $publicMessage, null, 500);
}

/**
 * Extrae el token Bearer del encabezado Authorization (compatible con Apache/XAMPP).
 */
function get_bearer_token(): ?string {
    $authHeader = $_SERVER['HTTP_AUTHORIZATION']
        ?? $_SERVER['REDIRECT_HTTP_AUTHORIZATION']
        ?? null;

    if ($authHeader === null && function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) {
            if (strtolower((string)$k) === 'authorization') {
                $authHeader = (string)$v;
                break;
            }
        }
    }

    if (!$authHeader) {
        return null;
    }

    if (preg_match('/^\s*Bearer\s+([A-Za-z0-9._\-]+)\s*$/i', $authHeader, $m)) {
        return $m[1];
    }

    return null;
}

/**
 * Exige autenticación válida por token Bearer y (opcionalmente) verifica el rol del usuario.
 */
function require_auth(array $allowedRoles = []): array {
    $token = get_bearer_token();
    if (!$token) {
        send_json(false, 'Autenticación requerida. Inicia sesión para continuar.', null, 401);
    }

    try {
        $pdo = get_db_connection();
        $stmt = $pdo->prepare(
            "SELECT id_usuario, nombre, correo, rol
             FROM usuarios
             WHERE api_token = ? AND activo = 1
             LIMIT 1"
        );
        $stmt->execute([$token]);
        $user = $stmt->fetch();
    } catch (Throwable $e) {
        send_server_error('Error al verificar la sesión.', $e);
    }

    if (!$user) {
        send_json(false, 'Sesión inválida o expirada. Inicia sesión nuevamente.', null, 401);
    }

    if (!empty($allowedRoles)) {
        $rolUpper = strtoupper((string)$user['rol']);
        $allowedUpper = array_map('strtoupper', $allowedRoles);
        if (!in_array($rolUpper, $allowedUpper, true)) {
            send_json(false, 'No tienes permisos suficientes para esta operación.', null, 403);
        }
    }

    return $user;
}

/**
 * Normaliza categorías de gasto (acepta con o sin tilde / mayúsculas desde Android).
 */
function normalize_expense_category(string $raw): string {
    $key = strtoupper(trim($raw));
    $map = [
        'MECANICA'    => 'Mecánica',
        'MECÁNICA'    => 'Mecánica',
        'PINTURA'     => 'Pintura',
        'LLANTAS'     => 'Llantas',
        'ESTETICA'    => 'Estética',
        'ESTÉTICA'    => 'Estética',
        'DETALLADO'   => 'Estética',
        'ELECTRICO'   => 'Eléctrico',
        'ELÉCTRICO'   => 'Eléctrico',
        'TRAMITES'    => 'Trámites',
        'TRÁMITES'    => 'Trámites',
        'IMPORTACION' => 'Importación',
        'IMPORTACIÓN' => 'Importación',
        'GENERAL'     => 'General',
        'OTRO'        => 'General',
    ];
    return $map[$key] ?? 'Mecánica';
}

/**
 * Normaliza la condición del vehículo para que coincida con el ENUM de MySQL.
 */
function normalize_vehicle_condition(string $raw): string {
    $key = strtoupper(trim($raw));
    $map = [
        'NUEVO'     => 'Nuevo',
        'SEMINUEVO' => 'Seminuevo',
        'USADO'     => 'Usado',
    ];
    return $map[$key] ?? 'Seminuevo';
}

/**
 * Convierte tipos numéricos de una fila de 'vehiculos' / 'vw_catalogo_publico' para Gson.
 */
function cast_vehicle(array $row): array {
    $row['anio'] = (int)$row['anio'];
    $row['millaje'] = (int)$row['millaje'];
    $row['precio'] = (float)$row['precio'];
    if (array_key_exists('costo_compra', $row)) {
        $row['costo_compra'] = (float)$row['costo_compra'];
    }
    if (array_key_exists('gastos_reacondicionamiento', $row)) {
        $row['gastos_reacondicionamiento'] = (float)$row['gastos_reacondicionamiento'];
    }
    return $row;
}

/**
 * Convierte tipos numéricos de una fila de 'vw_gastos_detalle'.
 */
function cast_expense(array $row): array {
    $row['monto'] = (float)$row['monto'];
    return $row;
}

/**
 * Convierte tipos numéricos de una fila de 'vw_facturas_detalle'.
 */
function cast_invoice(array $row): array {
    $row['precio_vehiculo'] = (float)$row['precio_vehiculo'];
    $row['servicios_monto'] = (float)$row['servicios_monto'];
    $row['isv'] = (float)$row['isv'];
    $row['total'] = (float)$row['total'];
    $row['porcentaje_prima'] = (float)$row['porcentaje_prima'];
    $row['cobrado_hoy'] = (float)$row['cobrado_hoy'];
    $row['saldo_financiado'] = (float)$row['saldo_financiado'];
    $row['plazo_meses'] = (int)$row['plazo_meses'];
    $row['cuota_mensual'] = (float)$row['cuota_mensual'];
    return $row;
}
