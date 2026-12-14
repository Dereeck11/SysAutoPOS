<?php
/**
 * Conexión PDO a la base de datos MySQL/MariaDB (sysautopos_db).
 * Permite sobrescribir credenciales mediante variables de entorno.
 */
function get_db_connection(): PDO {
    $host = getenv('SYSAUTOPOS_DB_HOST') ?: '127.0.0.1';
    $port = getenv('SYSAUTOPOS_DB_PORT') ?: '3306';
    $db   = getenv('SYSAUTOPOS_DB_NAME') ?: 'sysautopos_db';
    $user = getenv('SYSAUTOPOS_DB_USER') ?: 'root';
    $pass = getenv('SYSAUTOPOS_DB_PASS');
    if ($pass === false) {
        $pass = ''; // Valor por defecto local para XAMPP
    }

    $dsn = "mysql:host=$host;port=$port;dbname=$db;charset=utf8mb4";
    $options = [
        PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES   => false,
    ];

    return new PDO($dsn, $user, $pass, $options);
}
