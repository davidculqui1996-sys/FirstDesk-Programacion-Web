-- ============================================================================
-- FirstDesk Web - Script de Inicialización PostgreSQL (PA3 - Programación Web)
-- Se ejecuta automáticamente al levantar Docker (docker compose up -d)
-- ============================================================================

-- 1. Tabla: categorias
CREATE TABLE IF NOT EXISTS categorias (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Tabla: areas
CREATE TABLE IF NOT EXISTS areas (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    ubicacion VARCHAR(120) NOT NULL,
    responsable VARCHAR(100) NOT NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Tabla: activos (relacionada con categorias y areas)
CREATE TABLE IF NOT EXISTS activos (
    id BIGSERIAL PRIMARY KEY,
    codigo_patrimonial VARCHAR(30) NOT NULL UNIQUE,
    equipo VARCHAR(150) NOT NULL,
    marca VARCHAR(80) NOT NULL,
    numero_serie VARCHAR(80),
    estado VARCHAR(30) NOT NULL CHECK (estado IN ('Operativo', 'En Mantenimiento', 'De Baja')),
    costo_usd NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    fecha_adquisicion DATE NOT NULL DEFAULT CURRENT_DATE,
    categoria_id BIGINT NOT NULL REFERENCES categorias(id) ON DELETE RESTRICT,
    area_id BIGINT NOT NULL REFERENCES areas(id) ON DELETE RESTRICT,
    observaciones VARCHAR(300),
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- Datos iniciales de ejemplo (8 Categorías, 8 Áreas y 10 Activos TI)
-- ============================================================================
INSERT INTO categorias (nombre, descripcion, activo) VALUES
    ('Servidores', 'Servidores físicos rack y torre para infraestructura crítica', TRUE),
    ('Equipos de Red', 'Switches gestionables, routers, firewalls y access points', TRUE),
    ('Laptops', 'Equipos portátiles corporativos para trabajo híbrido y campo', TRUE),
    ('Estaciones de Trabajo', 'PCs de escritorio y workstations de alto rendimiento', TRUE),
    ('Impresoras', 'Impresoras láser multifunción y térmicas de red', TRUE),
    ('Almacenamiento', 'Cabinas NAS, SAN y unidades de respaldo empresarial', TRUE),
    ('Energía y UPS', 'Sistemas de alimentación ininterrumpida y PDUs', TRUE),
    ('Periféricos', 'Monitores profesionales, lectores de códigos y docking stations', TRUE)
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO areas (nombre, ubicacion, responsable) VALUES
    ('Tecnologías de la Información', 'Data Center Principal - Piso 2', 'David Culqui'),
    ('Operaciones', 'Planta Industrial - Nave A', 'Carlos Mendoza'),
    ('Administración y Finanzas', 'Sede Central - Piso 3', 'María Peralta'),
    ('Gerencia General', 'Sede Central - Piso 4', 'Jorge Salazar'),
    ('Recursos Humanos', 'Sede Central - Piso 1', 'Lucía Quispe'),
    ('Logística y Almacén', 'Centro de Distribución - Bloque B', 'Raúl Uribe'),
    ('Soporte Técnico', 'Mesa de Ayuda - Piso 2', 'Jhonatan Orizano'),
    ('Producción', 'Planta Industrial - Nave C', 'César Vila')
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO activos (codigo_patrimonial, equipo, marca, numero_serie, estado, costo_usd, fecha_adquisicion, categoria_id, area_id, observaciones) VALUES
    ('FD-00001', 'Servidor Dell PowerEdge R750', 'Dell', 'SN-DL-R750-001', 'Operativo', 6450.00, '2025-03-15', 1, 1, 'Nodo principal de virtualización'),
    ('FD-00002', 'Servidor HPE ProLiant DL380 Gen11', 'HP', 'SN-HP-DL380-002', 'Operativo', 5890.00, '2025-05-10', 1, 1, 'Servidor de base de datos PostgreSQL'),
    ('FD-00003', 'Switch Cisco Catalyst 9200L 48P', 'Cisco', 'SN-CS-9200-003', 'Operativo', 2780.00, '2025-06-22', 2, 1, 'Core de red piso 2'),
    ('FD-00004', 'Firewall Fortinet FortiGate 100F', 'Fortinet', 'SN-FG-100F-004', 'Operativo', 3150.00, '2025-07-01', 2, 1, 'Seguridad perimetral sede central'),
    ('FD-00005', 'Laptop Lenovo ThinkPad T14 Gen 5', 'Lenovo', 'SN-LN-T14-005', 'En Mantenimiento', 1420.00, '2025-08-18', 3, 7, 'Cambio de pasta térmica y limpieza'),
    ('FD-00006', 'Laptop Dell Latitude 5450', 'Dell', 'SN-DL-5450-006', 'Operativo', 1350.00, '2025-09-05', 3, 3, 'Asignada a coordinación financiera'),
    ('FD-00007', 'Workstation HP Z2 Tower G9', 'HP', 'SN-HP-Z2-007', 'Operativo', 2190.00, '2025-10-12', 4, 2, 'Estación CAD para operaciones'),
    ('FD-00008', 'Impresora Multifunción Epson EcoTank L6490', 'Epson', 'SN-EP-L6490-008', 'En Mantenimiento', 520.00, '2024-11-20', 5, 5, 'Mantenimiento preventivo de rodillos'),
    ('FD-00009', 'NAS Synology RackStation RS1221+', 'Synology', 'SN-SY-1221-009', 'Operativo', 2640.00, '2025-04-02', 6, 1, 'Respaldos diarios automatizados'),
    ('FD-00010', 'UPS APC Smart-UPS 3000VA Online', 'APC', 'SN-AP-3000-010', 'De Baja', 1680.00, '2022-02-14', 7, 6, 'Banco de baterías agotado, reemplazado')
ON CONFLICT (codigo_patrimonial) DO NOTHING;

-- ============================================================================
-- Índices B-Tree para optimización de consultas CRUD y filtros (PA3)
-- ============================================================================
CREATE INDEX IF NOT EXISTS idx_activos_categoria_id
    ON activos (categoria_id);

CREATE INDEX IF NOT EXISTS idx_activos_area_id
    ON activos (area_id);

CREATE INDEX IF NOT EXISTS idx_activos_estado_categoria_area
    ON activos (estado, categoria_id, area_id);

CREATE INDEX IF NOT EXISTS idx_activos_fecha_adquisicion
    ON activos (fecha_adquisicion DESC);

CREATE INDEX IF NOT EXISTS idx_activos_equipo_lower
    ON activos (LOWER(equipo) varchar_pattern_ops);

ANALYZE categorias;
ANALYZE areas;
ANALYZE activos;
