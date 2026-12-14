# SysAutoPOS — Sistema Integral POS y Gestión para Concesionario Automotriz

![Kotlin](https://img.shields.io/badge/Android-Kotlin-7F52FF?logo=kotlin&logoColor=white)
![PHP](https://img.shields.io/badge/Backend-PHP%208%2B%20REST%20API-777BB4?logo=php&logoColor=white)
![MySQL](https://img.shields.io/badge/Database-MySQL%20%2F%20MariaDB-4479A1?logo=mysql&logoColor=white)
![Material Design](https://img.shields.io/badge/UI-Material%20Design%20%2B%20ViewBinding-00897B)

**SysAutoPOS** (*AutoMotors*) es una plataforma cliente-servidor **Full-Stack** compuesta por una aplicación nativa **Android en Kotlin**, una **API REST en PHP (PDO)** y una base de datos relacional **MySQL/MariaDB** con triggers y vistas analíticas. Está diseñada para cubrir el ciclo operativo completo de un concesionario multimarca en Honduras: desde el catálogo y simulador de financiamiento para clientes hasta la facturación POS con control fiscal **SAR (CAI / RTN / ISV)**, Kardex de inventario, gastos de taller y expediente legal.

---

## Arquitectura del Sistema

```mermaid
flowchart LR
    subgraph Android["App Android Nativa (Kotlin)"]
        UI["Fragments + Material UI + ViewBinding"]
        Ctrl["Controllers + Coroutines"]
        Net["ApiOkhttp (OkHttp + Retrofit + Gson)"]
        UI --> Ctrl --> Net
    end

    subgraph Backend["API REST (PHP 8 + PDO)"]
        Auth["Bearer Token + RBAC (ADMIN / CAJERO / VENDEDOR)"]
        Endpoints["22 Endpoints JSON REST"]
        Auth --> Endpoints
    end

    subgraph DB["MySQL / MariaDB (sysautopos_db)"]
        Tables["8 Tablas Normalizadas (InnoDB)"]
        Triggers["3 Triggers Automáticos (Gastos y Kardex)"]
        Views["4 Vistas Analíticas (Catálogo, Dashboard, Facturas)"]
    end

    Net -- "HTTP/JSON + Bearer Auth" --> Auth
    Endpoints -- "PDO Prepared Statements" --> Tables
    Tables --> Triggers
    Tables --> Views
```

---

## Características Principales

### Modo Público (Clientes)
- **Catálogo de Vehículos:** exploración de unidades disponibles y reservadas con especificaciones técnicas, condición mecánica/estética y precios.
- **Comparador lado a lado:** comparación de múltiples vehículos en columnas para evaluar año, millaje, transmisión y precio.
- **Cotizador y Simulador de Financiamiento:** cálculo de prima, monto a financiar, intereses totales y cuota mensual con registro de solicitud comercial.

### Modo Interno con Control de Roles (RBAC)
- **Autenticación por Token Bearer:** inicio y cierre de sesión con tokens criptográficos (`random_bytes(32)`) y permisos diferenciados para `ADMIN`, `CAJERO` y `VENDEDOR`.
- **Dashboard Ejecutivo:** ventas del día, ingresos en caja, gastos de taller, flujo neto, unidades en stock/taller y valor total del inventario.
- **Módulo POS y Facturación Fiscal (Honduras):** emisión de facturas con número correlativo, **CAI SAR**, **RTN**, servicios adicionales, cálculo automático de **ISV**, ventas de **CONTADO** y **FINANCIADO**.
- **Inventario y Kardex:** alta de vehículos con VIN único, cambios de estado (`DISPONIBLE`, `TALLER`, `RESERVADO`, `VENDIDO`) y ajustes auditados de Kardex.
- **Gastos de Reacondicionamiento:** control de gastos por categoría (Mecánica, Pintura, Llantas, Estética, Eléctrico, Trámites, Importación) con actualización automática mediante trigger.
- **Expediente Digital y Alertas de Lote:** registro de documentación legal de traspaso y alertas automáticas de matrícula, mantenimiento y baja rotación.
- **Gestión de Usuarios y Reportes:** administración de personal (solo `ADMIN`) y resúmenes operativos.

---

## Estructura del Repositorio

```text
SysAutoPOS/
├── android-app/          # Aplicación Android nativa (Kotlin, Gradle Kotlin DSL, ViewBinding, OkHttp/Retrofit)
│   └── app/src/main/java/com/example/sysautopos/
│       ├── controllers/  # Auth, Cotizaciones, Facturas, Operaciones, Vehículos
│       ├── models/       # Modelos de datos serializados con Gson
│       ├── server/       # Cliente HTTP ApiOkhttp con detección Emulador/LAN
│       ├── ui/           # Login, Dashboard, Catálogo, Comparador, Cotizador, Inventario, POS, Operaciones
│       └── utils/        # SessionManager y utilidades de formato
├── api-php/              # Backend REST API en PHP 8+ (PDO, CORS, Bearer Auth, RBAC)
│   ├── alertas/
│   ├── auth/
│   ├── config/           # database.php (con soporte de variables de entorno) y helpers.php
│   ├── cotizaciones/
│   ├── dashboard/
│   ├── expediente/
│   ├── facturas/
│   ├── gastos/
│   ├── kardex/
│   ├── reportes/
│   └── vehiculos/
├── database/
│   └── sysautopos_db.sql # Esquema completo, 3 triggers, 4 vistas y datos seed de demostración
└── docs/
    ├── Informe_SysAutoPOS.docx
    └── Presentacion_SysAutoPOS.pptx
```

---

## Endpoints de la API REST

| Módulo | Endpoints | Autenticación |
| :--- | :--- | :--- |
| **Estado** | `GET /index.php` | Pública |
| **Autenticación** | `POST /auth/login.php`, `POST /auth/logout.php`, `GET /auth/listar_usuarios.php`, `POST /auth/registrar_usuario.php`, `POST /auth/eliminar_usuario.php` | Login público / Gestión `ADMIN` |
| **Vehículos** | `GET /vehiculos/catalogo.php`, `GET /vehiculos/comparar.php`, `GET /vehiculos/listar.php`, `POST /vehiculos/registrar.php`, `POST /vehiculos/actualizar_estado.php` | Catálogo y comparador públicos / Gestión interna |
| **Cotizaciones** | `POST /cotizaciones/solicitar.php`, `GET /cotizaciones/listar.php` | Solicitud pública / Listado interno |
| **Facturación POS** | `GET /facturas/listar.php`, `POST /facturas/crear.php` | Bearer Token (`ADMIN`, `CAJERO`, `VENDEDOR`) |
| **Gastos de Taller** | `GET /gastos/listar.php`, `POST /gastos/registrar.php` | Bearer Token |
| **Kardex** | `GET /kardex/listar.php`, `POST /kardex/ajustar.php` | Bearer Token |
| **Expediente y Alertas** | `GET /expediente/listar.php`, `POST /expediente/registrar.php`, `GET /alertas/listar.php` | Bearer Token |
| **Dashboard y Reportes** | `GET /dashboard/resumen.php`, `GET /reportes/resumen.php` | Bearer Token |

---

## Modelo de Base de Datos (`sysautopos_db`)

- **8 Tablas relacionales (`InnoDB`, `utf8mb4`):** `usuarios`, `vehiculos`, `gastos_reacondicionamiento`, `facturas`, `cotizaciones`, `kardex_movimientos`, `expediente_documentos`, `alertas_lote`.
- **3 Triggers automáticos:**
  - `trg_after_insert_gasto` / `trg_after_delete_gasto`: mantienen sincronizado el acumulado de gastos de reacondicionamiento de cada vehículo.
  - `trg_after_insert_factura`: marca automáticamente el vehículo como `VENDIDO` y registra la salida en `kardex_movimientos`.
- **4 Vistas SQL:** `vw_catalogo_publico`, `vw_gastos_detalle`, `vw_facturas_detalle`, `vw_dashboard_resumen`.

---

## Instalación y Ejecución Local

### 1. Base de Datos y API PHP (Docker o XAMPP)

**Opción A — Con Docker (1 comando):**
```bash
docker compose up --build -d
# Verifica el estado de la API en: http://localhost:8081/sysautopos_api/index.php
```

**Opción B — Con XAMPP local:**
1. Copia la carpeta `api-php/` dentro de `C:\xampp\htdocs\sysautopos_api\`.
2. Importa `database/sysautopos_db.sql` en phpMyAdmin, SQLyog o desde consola MySQL.
3. *(Opcional)* Si usas credenciales distintas a XAMPP por defecto, configura las variables indicadas en `api-php/.env.example`.
4. Verifica que Apache y MySQL estén activos abriendo `http://localhost/sysautopos_api/index.php`.

### 2. Aplicación Android (Android Studio)
1. Abre la carpeta `android-app/` en **Android Studio**.
2. Sincroniza Gradle y ejecuta en un **emulador Android** (se conecta automáticamente a `http://10.0.2.2/sysautopos_api/`).
3. Si pruebas en un **dispositivo físico**, actualiza `DEFAULT_LAN_HOST` en `ApiOkhttp.kt` con la IP local de tu servidor XAMPP.

### Usuarios de Demostración (incluidos en `sysautopos_db.sql`)

| Rol | Correo | Contraseña |
| :--- | :--- | :--- |
| **Administrador** | `admin@automotors.hn` | `admin123` |
| **Cajero** | `cajero@automotors.hn` | `cajero123` |
| **Vendedor** | `vendedor@automotors.hn` | `vendedor123` |

---

## Autor

**Dereeck Baruc Laínez Castellanos**  
Estudiante de Ingeniería en Computación — Universidad Tecnológica de Honduras (UTH)  
GitHub: [@Dereeck11](https://github.com/Dereeck11)
