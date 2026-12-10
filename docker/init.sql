-- ============================================================================
-- FirstDesk Social - Huancayo | Script de Inicialización PostgreSQL (EF / U4)
-- Plataforma Web Segura de Donación y Préstamo Solidario de Equipos TI y
-- Recursos Educativos para Estudiantes de Bajos Recursos en Huancayo, Junín.
-- Se ejecuta automáticamente al levantar Docker (docker compose up -d).
-- ============================================================================

-- 1. Tabla: categorias (tipos de recursos educativos y equipos TI solidarios)
CREATE TABLE IF NOT EXISTS categorias (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(255),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Tabla: areas (sedes educativas y centros de acopio en Huancayo, Junín)
CREATE TABLE IF NOT EXISTS areas (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    ubicacion VARCHAR(120) NOT NULL,
    responsable VARCHAR(100) NOT NULL,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Tabla: activos (inventario de equipos TI y recursos educativos donados)
CREATE TABLE IF NOT EXISTS activos (
    id BIGSERIAL PRIMARY KEY,
    codigo_patrimonial VARCHAR(30) NOT NULL UNIQUE,
    equipo VARCHAR(150) NOT NULL,
    marca VARCHAR(80) NOT NULL,
    numero_serie VARCHAR(80),
    estado VARCHAR(30) NOT NULL CHECK (estado IN ('Disponible', 'En Préstamo', 'En Reacondicionamiento', 'De Baja')),
    costo_usd NUMERIC(10, 2) NOT NULL DEFAULT 0.00,
    fecha_adquisicion DATE NOT NULL DEFAULT CURRENT_DATE,
    categoria_id BIGINT NOT NULL REFERENCES categorias(id) ON DELETE RESTRICT,
    area_id BIGINT NOT NULL REFERENCES areas(id) ON DELETE RESTRICT,
    observaciones VARCHAR(300),
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Tabla: usuarios (Autenticación y RBAC - contraseñas cifradas con BCrypt)
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    email VARCHAR(120) NOT NULL UNIQUE,
    distrito VARCHAR(80) NOT NULL,
    rol VARCHAR(30) NOT NULL CHECK (rol IN ('ROLE_ADMIN', 'ROLE_VOLUNTARIO', 'ROLE_BENEFICIARIO')),
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 5. Tabla: solicitudes_prestamo (gestión de préstamos solidarios + control anti-IDOR)
CREATE TABLE IF NOT EXISTS solicitudes_prestamo (
    id BIGSERIAL PRIMARY KEY,
    activo_id BIGINT NOT NULL REFERENCES activos(id) ON DELETE RESTRICT,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id) ON DELETE RESTRICT,
    institucion_educativa VARCHAR(120) NOT NULL,
    distrito VARCHAR(80) NOT NULL,
    motivo VARCHAR(300) NOT NULL,
    estado VARCHAR(30) NOT NULL CHECK (estado IN ('Pendiente', 'Aprobada', 'Devuelta', 'Rechazada')),
    fecha_solicitud DATE NOT NULL DEFAULT CURRENT_DATE,
    fecha_devolucion_estimada DATE NOT NULL,
    observacion_gestion VARCHAR(300),
    creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actualizado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 6. Tabla: auditoria_seguridad (bitácora de No Repudio y monitoreo - Unidad 4)
CREATE TABLE IF NOT EXISTS auditoria_seguridad (
    id BIGSERIAL PRIMARY KEY,
    usuario VARCHAR(60) NOT NULL,
    rol VARCHAR(40),
    evento VARCHAR(60) NOT NULL,
    recurso VARCHAR(160),
    detalle VARCHAR(300),
    ip_origen VARCHAR(60),
    fecha_hora TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ============================================================================
-- Datos iniciales contextualizados a la comunidad de Huancayo, Junín
-- ============================================================================
INSERT INTO categorias (nombre, descripcion, activo) VALUES
    ('Laptops Educativas', 'Equipos portátiles reacondicionados para estudiantes escolares y universitarios', TRUE),
    ('Tablets de Estudio', 'Tablets con biblioteca digital offline para zonas de baja conectividad', TRUE),
    ('PCs de Escritorio', 'Computadoras completas reacondicionadas para bibliotecas y aulas comunitarias', TRUE),
    ('Conectividad y Routers', 'Routers 4G LTE y repetidores Wi-Fi comunitarios para aulas periféricas', TRUE),
    ('Guías y Libros Digitales', 'Kits de memoria USB y guías de matemática, ciencia y programación escolar', TRUE),
    ('Impresoras Escolares', 'Equipos multifunción compartidos para impresión de material académico', TRUE),
    ('Periféricos y Audio', 'Audífonos con micrófono, cámaras web y teclados para clases virtuales', TRUE),
    ('Kits de Robótica y STEM', 'Placas Arduino, sensores y guías prácticas para talleres juveniles en Huancayo', TRUE)
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO areas (nombre, ubicacion, responsable) VALUES
    ('I.E. Santa Isabel', 'Av. Alameda de las Flores s/n, Huancayo', 'Prof. Elena Camarena'),
    ('I.E. Politécnico Regional del Centro', 'Av. Mariscal Castilla 1420, El Tambo', 'Prof. Carlos Mendoza'),
    ('I.E. Túpac Amaru', 'Jr. Próceres 480, Chilca - Huancayo', 'Prof. Rosaura Vila'),
    ('Centro Comunitario Justicia, Paz y Vida', 'Asentamiento Justicia, Paz y Vida, El Tambo', 'Coord. Lucía Quispe'),
    ('Biblioteca Municipal de Pilcomayo', 'Plaza Principal s/n, Pilcomayo - Huancayo', 'Lic. Raúl Uribe'),
    ('I.E. Mariscal Castilla', 'Av. Mariátegui 610, El Tambo - Huancayo', 'Prof. Jorge Salazar'),
    ('Centro de Acopio TIC Solidario', 'Av. San Carlos 1980, Huancayo', 'David Culqui'),
    ('I.E. San Agustín de Cajas', 'Jr. Bolívar 230, San Agustín de Cajas', 'Prof. César Huamán')
ON CONFLICT (nombre) DO NOTHING;

-- Usuarios iniciales con contraseñas cifradas mediante BCrypt (costo 10, sal única):
-- admin       -> AdminHy0#2026      (ROLE_ADMIN)
-- voluntario  -> Voluntario#2026    (ROLE_VOLUNTARIO)
-- estudiante  -> Estudiante#2026    (ROLE_BENEFICIARIO)
-- estudiante2 -> Estudiante#2026    (ROLE_BENEFICIARIO)
INSERT INTO usuarios (username, password_hash, nombre_completo, email, distrito, rol, activo) VALUES
    ('admin', '$2a$10$GvhXdRR6a011NohsYAw/dOcWxweYAOqxeuzTvKbfrA7t96BiG1EsC', 'David Culqui Flores', 'admin@firstdesksocial.org.pe', 'Huancayo', 'ROLE_ADMIN', TRUE),
    ('voluntario', '$2a$10$J2kvkewgmtv6Qzqg8ksAkex9AFC9N9Czy/VBtTqoWlrkhI7uz6QSe', 'Lucía Quispe Huamán', 'voluntario@firstdesksocial.org.pe', 'El Tambo', 'ROLE_VOLUNTARIO', TRUE),
    ('estudiante', '$2a$10$SMwXJWzAeP4BR1YJS22FeOmkQ0byTtoWmh.Pdz3x9S6ujMUZpSZue', 'Mateo Rojas Paredes', 'mateo.rojas@colegiohyo.edu.pe', 'Chilca', 'ROLE_BENEFICIARIO', TRUE),
    ('estudiante2', '$2a$10$/7TYn/T7c8dzFa.tsBB1yesAxRDcIx2.uN1M6zHHjaKZJyUQXxYi2', 'Camila Huamán Sedano', 'camila.huaman@colegiohyo.edu.pe', 'Pilcomayo', 'ROLE_BENEFICIARIO', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO activos (codigo_patrimonial, equipo, marca, numero_serie, estado, costo_usd, fecha_adquisicion, categoria_id, area_id, observaciones) VALUES
    ('FDS-HYO-001', 'Laptop Lenovo ThinkPad T14 Reacondicionada', 'Lenovo', 'SN-HYO-T14-001', 'Disponible', 420.00, '2026-09-12', 1, 1, 'Donada por empresa aliada - SSD 256GB, 8GB RAM, LibreOffice y Python'),
    ('FDS-HYO-002', 'Laptop Dell Latitude 5420 Escolar', 'Dell', 'SN-HYO-DL54-002', 'Disponible', 390.00, '2026-09-20', 1, 2, 'Batería nueva instalada en jornada de voluntariado TIC'),
    ('FDS-HYO-003', 'Tablet Samsung Galaxy Tab A8 10.5"', 'Samsung', 'SN-HYO-TAB-003', 'En Préstamo', 190.00, '2026-10-01', 2, 3, 'Incluye biblioteca offline Khan Academy y guías MINEDU'),
    ('FDS-HYO-004', 'Tablet Lenovo Tab M10 HD + Funda', 'Lenovo', 'SN-HYO-M10-004', 'Disponible', 165.00, '2026-10-08', 2, 4, 'Equipada con apps de lectura y matemática básica'),
    ('FDS-HYO-005', 'PC Escritorio HP ProDesk 600 G5 + Monitor 22"', 'HP', 'SN-HYO-HP60-005', 'Disponible', 310.00, '2026-10-14', 3, 5, 'Lista para sala de estudio comunitaria de Pilcomayo'),
    ('FDS-HYO-006', 'Router 4G LTE Comunitario TP-Link TL-MR100', 'TP-Link', 'SN-HYO-NET-006', 'Disponible', 95.00, '2026-10-18', 4, 8, 'Cobertura Wi-Fi solidaria para aula de refuerzo en San Agustín de Cajas'),
    ('FDS-HYO-007', 'Kit de 10 Guías Preuniversitarias + USB Offline', 'Editorial Solidaria', 'KIT-HYO-EDU-007', 'Disponible', 60.00, '2026-10-25', 5, 6, 'Material completo de matemática, física y programación web inicial'),
    ('FDS-HYO-008', 'Impresora Multifunción Epson EcoTank L3250', 'Epson', 'SN-HYO-EP32-008', 'En Reacondicionamiento', 210.00, '2026-11-02', 6, 7, 'Limpieza de cabezales y recarga de tinta solidaria en curso'),
    ('FDS-HYO-009', 'Kit Audio-Video Logitech H390 + Webcam C270', 'Logitech', 'SN-HYO-LOG-009', 'Disponible', 75.00, '2026-11-09', 7, 4, 'Para talleres virtuales de orientación vocacional y becas'),
    ('FDS-HYO-010', 'Kit Robótica Educativa Arduino Uno + Sensores', 'Arduino', 'SN-HYO-ARD-010', 'Disponible', 110.00, '2026-11-18', 8, 2, 'Usado en club escolar de programación y robótica en El Tambo'),
    ('FDS-HYO-011', 'Laptop HP ProBook 440 G7 Reacondicionada', 'HP', 'SN-HYO-PB44-011', 'En Préstamo', 405.00, '2026-11-22', 1, 5, 'Asignada para culminación de proyecto técnico estudiantil'),
    ('FDS-HYO-012', 'Monitor LED 19" Dell (Respaldo de Repuestos)', 'Dell', 'SN-HYO-MON-012', 'De Baja', 55.00, '2023-04-10', 7, 7, 'Fuente dañada; derivado a reciclaje responsable RAEE en Huancayo')
ON CONFLICT (codigo_patrimonial) DO NOTHING;

INSERT INTO solicitudes_prestamo (activo_id, usuario_id, institucion_educativa, distrito, motivo, estado, fecha_solicitud, fecha_devolucion_estimada, observacion_gestion)
SELECT 3, 3, 'I.E. Túpac Amaru - Chilca', 'Chilca',
       'Acceso a guías de matemática y preparación escolar de 5.° de secundaria sin internet fijo en casa',
       'Aprobada', '2026-11-28', '2027-01-15', 'Entregado con acta solidaria y verificación de identidad en sede Chilca'
WHERE NOT EXISTS (SELECT 1 FROM solicitudes_prestamo WHERE activo_id = 3 AND usuario_id = 3);

INSERT INTO solicitudes_prestamo (activo_id, usuario_id, institucion_educativa, distrito, motivo, estado, fecha_solicitud, fecha_devolucion_estimada, observacion_gestion)
SELECT 11, 4, 'Biblioteca Municipal de Pilcomayo', 'Pilcomayo',
       'Desarrollo de tareas académicas de programación y postulación a Beca 18',
       'Aprobada', '2026-12-01', '2027-01-20', 'Aprobado por coordinación solidaria en sede Pilcomayo'
WHERE NOT EXISTS (SELECT 1 FROM solicitudes_prestamo WHERE activo_id = 11 AND usuario_id = 4);

INSERT INTO solicitudes_prestamo (activo_id, usuario_id, institucion_educativa, distrito, motivo, estado, fecha_solicitud, fecha_devolucion_estimada, observacion_gestion)
SELECT 1, 4, 'I.E. José Carlos Mariátegui - Pilcomayo', 'Pilcomayo',
       'Préstamo temporal para taller de ofimática y proyecto escolar de ciencias',
       'Pendiente', '2026-12-08', '2027-01-30', NULL
WHERE NOT EXISTS (SELECT 1 FROM solicitudes_prestamo WHERE activo_id = 1 AND usuario_id = 4);

INSERT INTO auditoria_seguridad (usuario, rol, evento, recurso, detalle, ip_origen)
SELECT 'admin', 'ROLE_ADMIN', 'SISTEMA_INICIALIZADO', 'docker/init.sql',
       'Esquema relacional y políticas de seguridad inicializadas para FirstDesk Social - Huancayo', '127.0.0.1'
WHERE NOT EXISTS (SELECT 1 FROM auditoria_seguridad WHERE evento = 'SISTEMA_INICIALIZADO');

-- ============================================================================
-- Índices B-Tree para optimización de consultas CRUD, filtros y auditoría
-- ============================================================================
CREATE INDEX IF NOT EXISTS idx_activos_categoria_id ON activos (categoria_id);
CREATE INDEX IF NOT EXISTS idx_activos_area_id ON activos (area_id);
CREATE INDEX IF NOT EXISTS idx_activos_estado_categoria_area ON activos (estado, categoria_id, area_id);
CREATE INDEX IF NOT EXISTS idx_activos_fecha_adquisicion ON activos (fecha_adquisicion DESC);
CREATE INDEX IF NOT EXISTS idx_activos_equipo_lower ON activos (LOWER(equipo) varchar_pattern_ops);
CREATE INDEX IF NOT EXISTS idx_usuarios_rol ON usuarios (rol);
CREATE INDEX IF NOT EXISTS idx_solicitudes_activo_id ON solicitudes_prestamo (activo_id);
CREATE INDEX IF NOT EXISTS idx_solicitudes_usuario_id ON solicitudes_prestamo (usuario_id);
CREATE INDEX IF NOT EXISTS idx_solicitudes_estado ON solicitudes_prestamo (estado);
CREATE INDEX IF NOT EXISTS idx_auditoria_fecha_hora ON auditoria_seguridad (fecha_hora DESC);

ANALYZE categorias;
ANALYZE areas;
ANALYZE activos;
ANALYZE usuarios;
ANALYZE solicitudes_prestamo;
ANALYZE auditoria_seguridad;
