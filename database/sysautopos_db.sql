-- ============================================================================
-- SysAutoPOS - Base de Datos Oficial (Compatible con SQLyog / MariaDB / MySQL)
-- Concesionario de Vehículos Multimarca AutoMotors
-- Si la base de datos ya existe, la elimina y la vuelve a crear desde cero.
-- ============================================================================

DROP DATABASE IF EXISTS sysautopos_db;
CREATE DATABASE sysautopos_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE sysautopos_db;

-- ============================================================================
-- 1. TABLA: usuarios (Administradores, Cajeros y Vendedores)
-- ============================================================================
CREATE TABLE usuarios (
    id_usuario INT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(120) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    rol ENUM('ADMIN', 'CAJERO', 'VENDEDOR') NOT NULL DEFAULT 'CAJERO',
    activo TINYINT(1) NOT NULL DEFAULT 1,
    api_token VARCHAR(64) NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_usuarios_api_token (api_token)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 2. TABLA: vehiculos (Inventario y Catálogo)
-- ============================================================================
CREATE TABLE vehiculos (
    id_vehiculo VARCHAR(20) PRIMARY KEY,
    vin VARCHAR(30) NOT NULL UNIQUE,
    placa VARCHAR(20) DEFAULT '',
    marca VARCHAR(60) NOT NULL,
    modelo VARCHAR(80) NOT NULL,
    anio INT NOT NULL,
    version VARCHAR(60) DEFAULT '',
    categoria ENUM('Sedán', 'SUV', 'Pick-up', 'Hatchback', 'Deportivo', 'Otro') NOT NULL DEFAULT 'Sedán',
    color VARCHAR(40) NOT NULL,
    millaje INT NOT NULL DEFAULT 0,
    transmision VARCHAR(30) NOT NULL DEFAULT 'Automática',
    combustible VARCHAR(30) NOT NULL DEFAULT 'Gasolina',
    condicion ENUM('Nuevo', 'Seminuevo', 'Usado') NOT NULL DEFAULT 'Seminuevo',
    condicion_mecanica VARCHAR(120) NOT NULL DEFAULT 'Excelente',
    condicion_estetica VARCHAR(120) NOT NULL DEFAULT 'Excelente',
    precio DECIMAL(12,2) NOT NULL,
    costo_compra DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    gastos_reacondicionamiento DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    estado ENUM('DISPONIBLE', 'TALLER', 'RESERVADO', 'VENDIDO') NOT NULL DEFAULT 'DISPONIBLE',
    afecta_kardex TINYINT(1) NOT NULL DEFAULT 1,
    vencimiento_matricula DATE NULL,
    proximo_mantenimiento DATE NULL,
    imagen_url VARCHAR(255) DEFAULT NULL,
    fecha_ingreso TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 3. TABLA: gastos_reacondicionamiento (Gastos por vehículo / taller)
-- ============================================================================
CREATE TABLE gastos_reacondicionamiento (
    id_gasto VARCHAR(20) PRIMARY KEY,
    id_vehiculo VARCHAR(20) NOT NULL,
    categoria ENUM('Mecánica', 'Pintura', 'Llantas', 'Estética', 'Eléctrico', 'Trámites', 'Importación', 'General') NOT NULL DEFAULT 'Mecánica',
    descripcion VARCHAR(255) NOT NULL,
    proveedor VARCHAR(120) NOT NULL,
    monto DECIMAL(12,2) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_gastos_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 4. TABLA: facturas (Módulo POS / Facturación con datos SAR)
-- ============================================================================
CREATE TABLE facturas (
    id_factura INT AUTO_INCREMENT PRIMARY KEY,
    numero_factura VARCHAR(30) NOT NULL UNIQUE,
    cai_sar VARCHAR(60) NOT NULL DEFAULT '35BD6A-0195F4-B342A1-6E78C0-202601-1A',
    cliente VARCHAR(120) NOT NULL,
    rtn VARCHAR(30) NOT NULL,
    telefono VARCHAR(30) DEFAULT '',
    tipo_venta ENUM('CONTADO', 'FINANCIADO') NOT NULL DEFAULT 'CONTADO',
    metodo_pago VARCHAR(40) NOT NULL DEFAULT 'Efectivo',
    id_vehiculo VARCHAR(20) NOT NULL,
    precio_vehiculo DECIMAL(12,2) NOT NULL,
    servicios_detalle VARCHAR(255) NOT NULL DEFAULT 'Sin servicios',
    servicios_monto DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    isv DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(12,2) NOT NULL,
    porcentaje_prima DECIMAL(5,2) NOT NULL DEFAULT 100.00,
    cobrado_hoy DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    saldo_financiado DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    plazo_meses INT NOT NULL DEFAULT 0,
    cuota_mensual DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    id_usuario INT NULL,
    cajero VARCHAR(100) NOT NULL DEFAULT 'Cajero POS',
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_facturas_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_facturas_usuario
        FOREIGN KEY (id_usuario) REFERENCES usuarios(id_usuario)
        ON UPDATE CASCADE ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 5. TABLA: cotizaciones (Cotizador público y simulador de financiamiento)
-- ============================================================================
CREATE TABLE cotizaciones (
    id_cotizacion INT AUTO_INCREMENT PRIMARY KEY,
    id_vehiculo VARCHAR(20) NOT NULL,
    precio DECIMAL(12,2) NOT NULL,
    prima DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    porcentaje_prima DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    plazo_meses INT NOT NULL DEFAULT 0,
    tasa_anual DECIMAL(5,2) NOT NULL DEFAULT 14.00,
    monto_financiar DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    cuota_mensual DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_intereses DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_pagar DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    cliente_nombre VARCHAR(120) NOT NULL,
    cliente_telefono VARCHAR(30) NOT NULL,
    estado ENUM('PENDIENTE', 'CONTACTADO', 'APROBADA', 'RECHAZADA') NOT NULL DEFAULT 'PENDIENTE',
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_cotizaciones_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 6. TABLA: kardex_movimientos (Control de inventario y cuadres de Kardex)
-- ============================================================================
CREATE TABLE kardex_movimientos (
    id_movimiento INT AUTO_INCREMENT PRIMARY KEY,
    id_vehiculo VARCHAR(20) NOT NULL,
    tipo_movimiento ENUM('ENTRADA', 'SALIDA', 'AJUSTE_POS', 'AJUSTE_NEG') NOT NULL,
    cantidad INT NOT NULL DEFAULT 1,
    afecta_kardex TINYINT(1) NOT NULL DEFAULT 1,
    motivo VARCHAR(200) NOT NULL,
    usuario VARCHAR(100) NOT NULL DEFAULT 'Sistema',
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_kardex_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 7. TABLA: expediente_documentos (Expediente Digital de Traspaso Legal)
-- ============================================================================
CREATE TABLE expediente_documentos (
    id_documento INT AUTO_INCREMENT PRIMARY KEY,
    id_vehiculo VARCHAR(20) NOT NULL,
    numero_factura VARCHAR(30) NULL,
    tipo_documento ENUM('BOLETA_REVISION', 'RTN', 'IDENTIDAD', 'CONTRATO_COMPRAVENTA', 'TRASPASO', 'OTRO') NOT NULL,
    nombre_archivo VARCHAR(180) NOT NULL,
    ruta_archivo VARCHAR(255) NOT NULL,
    observaciones VARCHAR(255) DEFAULT '',
    fecha_subida TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_expediente_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- 8. TABLA: alertas_lote (Alertas de Documentación, Mantenimiento y Rotación)
-- ============================================================================
CREATE TABLE alertas_lote (
    id_alerta INT AUTO_INCREMENT PRIMARY KEY,
    id_vehiculo VARCHAR(20) NOT NULL,
    tipo_alerta ENUM('MATRICULA', 'MANTENIMIENTO', 'BAJA_ROTACION') NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    fecha_vencimiento DATE NULL,
    estado ENUM('ACTIVA', 'ATENDIDA') NOT NULL DEFAULT 'ACTIVA',
    creada_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_alertas_vehiculo
        FOREIGN KEY (id_vehiculo) REFERENCES vehiculos(id_vehiculo)
        ON UPDATE CASCADE ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================================
-- TRIGGERS AUTOMÁTICOS
-- ============================================================================
DELIMITER //

CREATE TRIGGER trg_after_insert_gasto
AFTER INSERT ON gastos_reacondicionamiento
FOR EACH ROW
BEGIN
    UPDATE vehiculos
    SET gastos_reacondicionamiento = gastos_reacondicionamiento + NEW.monto
    WHERE id_vehiculo = NEW.id_vehiculo;
END//

CREATE TRIGGER trg_after_delete_gasto
AFTER DELETE ON gastos_reacondicionamiento
FOR EACH ROW
BEGIN
    UPDATE vehiculos
    SET gastos_reacondicionamiento = GREATEST(0, gastos_reacondicionamiento - OLD.monto)
    WHERE id_vehiculo = OLD.id_vehiculo;
END//

CREATE TRIGGER trg_after_insert_factura
AFTER INSERT ON facturas
FOR EACH ROW
BEGIN
    UPDATE vehiculos
    SET estado = 'VENDIDO'
    WHERE id_vehiculo = NEW.id_vehiculo;

    INSERT INTO kardex_movimientos (id_vehiculo, tipo_movimiento, cantidad, afecta_kardex, motivo, usuario)
    VALUES (NEW.id_vehiculo, 'SALIDA', 1, 1, CONCAT('Venta factura ', NEW.numero_factura), NEW.cajero);
END//

DELIMITER ;

-- ============================================================================
-- VISTAS REQUERIDAS POR LA API PHP
-- ============================================================================

-- 1. Vista Catálogo Público (vehículos disponibles y reservados)
CREATE VIEW vw_catalogo_publico AS
SELECT
    id_vehiculo,
    vin,
    placa,
    marca,
    modelo,
    anio,
    version,
    categoria,
    color,
    millaje,
    transmision,
    combustible,
    condicion,
    condicion_mecanica,
    condicion_estetica,
    precio,
    estado,
    afecta_kardex,
    vencimiento_matricula,
    proximo_mantenimiento,
    imagen_url,
    fecha_ingreso
FROM vehiculos
WHERE estado IN ('DISPONIBLE', 'RESERVADO')
ORDER BY anio DESC, precio ASC;

-- 2. Vista Detalle de Gastos de Reacondicionamiento
CREATE VIEW vw_gastos_detalle AS
SELECT
    g.id_gasto,
    g.id_vehiculo,
    CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo,
    g.categoria,
    g.descripcion,
    g.proveedor,
    g.monto,
    g.fecha
FROM gastos_reacondicionamiento g
INNER JOIN vehiculos v ON v.id_vehiculo = g.id_vehiculo
ORDER BY g.fecha DESC;

-- 3. Vista Detalle de Facturas
CREATE VIEW vw_facturas_detalle AS
SELECT
    f.id_factura,
    f.numero_factura,
    f.cai_sar,
    f.cliente,
    f.rtn,
    f.telefono,
    f.tipo_venta,
    f.metodo_pago,
    f.id_vehiculo,
    CONCAT(v.marca, ' ', v.modelo, ' ', v.anio) AS vehiculo,
    v.vin,
    v.placa,
    f.precio_vehiculo,
    f.servicios_detalle,
    f.servicios_monto,
    f.isv,
    f.total,
    f.porcentaje_prima,
    f.cobrado_hoy,
    f.saldo_financiado,
    f.plazo_meses,
    f.cuota_mensual,
    f.id_usuario,
    f.cajero,
    f.fecha
FROM facturas f
INNER JOIN vehiculos v ON v.id_vehiculo = f.id_vehiculo
ORDER BY f.fecha DESC;

-- 4. Vista Resumen del Dashboard
CREATE VIEW vw_dashboard_resumen AS
SELECT
    COALESCE((SELECT SUM(total) FROM facturas WHERE DATE(fecha) = CURDATE()), 0.00) AS ventas_dia,
    COALESCE((SELECT SUM(cobrado_hoy) FROM facturas), 0.00) AS ingresos_caja,
    COALESCE((SELECT SUM(monto) FROM gastos_reacondicionamiento), 0.00) AS gastos_taller,
    (COALESCE((SELECT SUM(cobrado_hoy) FROM facturas), 0.00) - COALESCE((SELECT SUM(monto) FROM gastos_reacondicionamiento), 0.00)) AS flujo_neto,
    (SELECT COUNT(*) FROM facturas) AS facturas_emitidas,
    (SELECT COUNT(*) FROM vehiculos WHERE estado = 'DISPONIBLE') AS unidades_stock,
    (SELECT COUNT(*) FROM vehiculos WHERE estado = 'TALLER') AS unidades_taller,
    COALESCE((SELECT SUM(precio) FROM vehiculos WHERE estado IN ('DISPONIBLE', 'TALLER', 'RESERVADO')), 0.00) AS valor_inventario;

-- ============================================================================
-- DATOS INICIALES DE PRUEBA (SEED)
-- ============================================================================

INSERT INTO usuarios (nombre, correo, password, rol, activo) VALUES
('Jose Antonio Rodriguez', 'admin@automotors.hn', 'admin123', 'ADMIN', 1),
('Carlos Cajero', 'cajero@automotors.hn', 'cajero123', 'CAJERO', 1),
('Maria Vendedora', 'vendedor@automotors.hn', 'vendedor123', 'VENDEDOR', 1);

INSERT INTO vehiculos
(id_vehiculo, vin, placa, marca, modelo, anio, version, categoria, color, millaje, transmision, combustible, condicion, condicion_mecanica, condicion_estetica, precio, costo_compra, estado, vencimiento_matricula, proximo_mantenimiento)
VALUES
('VEH-001', '1HGBH41JXMN109186', 'HAA-4521', 'Toyota', 'Corolla', 2022, 'LE', 'Sedán', 'Blanco Perla', 32500, 'Automática', 'Gasolina', 'Seminuevo', 'Excelente - Servicio al día', 'Impecable 9.5/10', 465000.00, 385000.00, 'DISPONIBLE', '2027-02-15', '2026-12-20'),
('VEH-002', '2HGFC2F59MH512340', 'HAB-8810', 'Honda', 'Civic', 2021, 'EX', 'Sedán', 'Gris Metálico', 41200, 'Automática', 'Gasolina', 'Seminuevo', 'Muy buena', 'Excelente 9/10', 445000.00, 365000.00, 'DISPONIBLE', '2027-01-30', '2026-12-25'),
('VEH-003', '5NPE24AF8KH774129', 'HAC-3312', 'Hyundai', 'Tucson', 2023, 'GLS', 'SUV', 'Azul Marino', 19800, 'Automática', 'Gasolina', 'Seminuevo', 'Excelente', 'Impecable 10/10', 640000.00, 540000.00, 'DISPONIBLE', '2027-04-10', '2027-01-15'),
('VEH-004', 'KNDPM3AC6M7854321', 'HAD-9021', 'Kia', 'Sportage', 2022, 'LX', 'SUV', 'Rojo Vino', 28400, 'Automática', 'Gasolina', 'Seminuevo', 'Excelente', 'Muy buena 9/10', 610000.00, 515000.00, 'DISPONIBLE', '2027-03-05', '2027-01-10'),
('VEH-005', '1FTFW1E50MFA12345', 'HAE-5567', 'Ford', 'Ranger', 2022, 'XLT 4x4', 'Pick-up', 'Negro Obsidiana', 38000, 'Automática', 'Diésel', 'Seminuevo', 'En revisión de suspensión', 'Buena 8.5/10', 780000.00, 650000.00, 'TALLER', '2026-12-28', '2026-12-10'),
('VEH-006', 'MMBJNKB40ND045678', 'HAF-7743', 'Mitsubishi', 'L200', 2023, 'Sportero 4x4', 'Pick-up', 'Plata', 22100, 'Mecánica', 'Diésel', 'Seminuevo', 'Excelente', 'Impecable 9.5/10', 815000.00, 695000.00, 'DISPONIBLE', '2027-05-20', '2027-02-01'),
('VEH-007', 'JM1BPABL5M1319876', 'HAG-1190', 'Mazda', '3', 2021, 'Touring', 'Hatchback', 'Rojo Cristal', 45900, 'Automática', 'Gasolina', 'Usado', 'Muy buena', 'Muy buena 8.5/10', 420000.00, 340000.00, 'RESERVADO', '2027-01-18', '2026-12-22'),
('VEH-008', '3N1AB8CV1MY245670', 'HAH-6620', 'Nissan', 'Sentra', 2021, 'SR', 'Sedán', 'Blanco', 39000, 'Automática', 'Gasolina', 'Seminuevo', 'Excelente', 'Muy buena 9/10', 410000.00, 330000.00, 'DISPONIBLE', '2027-03-15', '2027-01-20');

-- Movimientos iniciales de Kardex (Entradas de inventario)
INSERT INTO kardex_movimientos (id_vehiculo, tipo_movimiento, cantidad, afecta_kardex, motivo, usuario) VALUES
('VEH-001', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-002', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-003', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-004', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-005', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-006', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-007', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez'),
('VEH-008', 'ENTRADA', 1, 1, 'Ingreso inicial de inventario', 'Jose Antonio Rodriguez');

-- Gastos de reacondicionamiento (El trigger actualiza vehiculos.gastos_reacondicionamiento)
INSERT INTO gastos_reacondicionamiento (id_gasto, id_vehiculo, categoria, descripcion, proveedor, monto) VALUES
('GST-2011', 'VEH-005', 'Mecánica', 'Cambio de amortiguadores y alineación 4x4', 'Taller El Progreso', 12500.00),
('GST-2012', 'VEH-001', 'Estética', 'Pulido cerámico y lavado profundo de tapicería', 'AutoSpa HN', 3800.00),
('GST-2013', 'VEH-002', 'Llantas', 'Juego de 2 llantas delanteras nuevas', 'Llantas del Norte', 6400.00);

-- Factura de ejemplo (El trigger marca VEH-008 como VENDIDO y registra salida en Kardex)
INSERT INTO facturas
(numero_factura, cliente, rtn, telefono, tipo_venta, metodo_pago, id_vehiculo, precio_vehiculo, servicios_detalle, servicios_monto, isv, total, porcentaje_prima, cobrado_hoy, saldo_financiado, plazo_meses, cuota_mensual, id_usuario, cajero)
VALUES
('FAC-001046', 'Juan Carlos Mejía', '08011990123456', '9988-7766', 'CONTADO', 'Transferencia', 'VEH-008', 410000.00, 'Trámite de traspaso', 4500.00, 62175.00, 476675.00, 100.00, 476675.00, 0.00, 0, 0.00, 2, 'Carlos Cajero');

-- Cotización de ejemplo
INSERT INTO cotizaciones
(id_vehiculo, precio, prima, porcentaje_prima, plazo_meses, tasa_anual, monto_financiar, cuota_mensual, total_intereses, total_pagar, cliente_nombre, cliente_telefono)
VALUES
('VEH-003', 640000.00, 128000.00, 20.00, 48, 14.00, 512000.00, 13991.15, 159575.20, 799575.20, 'Ana Sofía López', '9845-1200');

-- Alertas de lote de ejemplo
INSERT INTO alertas_lote (id_vehiculo, tipo_alerta, descripcion, fecha_vencimiento, estado) VALUES
('VEH-005', 'MATRICULA', 'Matrícula próxima a vencer en menos de 30 días', '2026-12-28', 'ACTIVA'),
('VEH-005', 'MANTENIMIENTO', 'Mantenimiento preventivo en taller pendiente de cierre', '2026-12-10', 'ACTIVA'),
('VEH-007', 'BAJA_ROTACION', 'Unidad con más de 45 días en lote', NULL, 'ACTIVA');
