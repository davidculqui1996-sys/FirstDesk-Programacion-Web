-- ============================================================================
-- FirstDesk Web - Script de Benchmark SQL (ANTES vs DESPUÉS) para PA3
-- Ejecutar en PostgreSQL:
--   docker exec -i firstdesk-postgres psql -U postgres -d firstdesk_db < scripts/benchmark_optimizacion.sql
-- ============================================================================

\echo '========================================================================'
\echo '  FASE 1: ANTES DE OPTIMIZAR (SIN INDICES SECUNDARIOS + SELECT *)'
\echo '========================================================================'

DROP INDEX IF EXISTS idx_activos_categoria_id;
DROP INDEX IF EXISTS idx_activos_area_id;
DROP INDEX IF EXISTS idx_activos_estado_categoria_area;
DROP INDEX IF EXISTS idx_activos_fecha_adquisicion;
DROP INDEX IF EXISTS idx_activos_equipo_lower;
ANALYZE activos;

\echo '--- [ANTES Q1] Filtro compuesto por estado + categoria + area (sin indice) ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM activos a
JOIN categorias c ON c.id = a.categoria_id
JOIN areas ar ON ar.id = a.area_id
WHERE a.estado = 'En Mantenimiento'
  AND a.categoria_id = 3
  AND a.area_id = 7
ORDER BY a.fecha_adquisicion DESC;

\echo '--- [ANTES Q2] Busqueda de texto por prefijo con ILIKE (sin indice funcional) ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM activos
WHERE equipo ILIKE 'Servidor Dell%';

\echo '--- [ANTES Q3] Reporte agregado por categoria y estado (sin indices) ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT c.nombre, a.estado, COUNT(*) AS total, SUM(a.costo_usd) AS inversion
FROM activos a
JOIN categorias c ON c.id = a.categoria_id
GROUP BY c.nombre, a.estado
ORDER BY total DESC;

\echo '========================================================================'
\echo '  FASE 2: APLICANDO ESTRATEGIAS DE OPTIMIZACION (INDICES + PROYECCION + PAGINACION)'
\echo '========================================================================'

CREATE INDEX idx_activos_categoria_id ON activos (categoria_id);
CREATE INDEX idx_activos_area_id ON activos (area_id);
CREATE INDEX idx_activos_estado_categoria_area ON activos (estado, categoria_id, area_id);
CREATE INDEX idx_activos_fecha_adquisicion ON activos (fecha_adquisicion DESC);
CREATE INDEX idx_activos_equipo_lower ON activos (LOWER(equipo) varchar_pattern_ops);
ANALYZE categorias;
ANALYZE areas;
ANALYZE activos;

\echo '--- [DESPUES Q1] Filtro compuesto con indice + columnas especificas + paginacion ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT a.id, a.codigo_patrimonial, a.equipo, a.marca, a.estado, a.costo_usd,
       c.nombre AS categoria, ar.nombre AS area
FROM activos a
INNER JOIN categorias c ON c.id = a.categoria_id
INNER JOIN areas ar ON ar.id = a.area_id
WHERE a.estado = 'En Mantenimiento'
  AND a.categoria_id = 3
  AND a.area_id = 7
ORDER BY a.fecha_adquisicion DESC
LIMIT 20 OFFSET 0;

\echo '--- [DESPUES Q2] Busqueda de texto con indice funcional LOWER + varchar_pattern_ops ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, codigo_patrimonial, equipo, estado
FROM activos
WHERE LOWER(equipo) LIKE 'servidor dell%'
LIMIT 20;

\echo '--- [DESPUES Q3] Reporte agregado con Index Only / Index Scan ---'
EXPLAIN (ANALYZE, BUFFERS)
SELECT c.nombre, a.estado, COUNT(*) AS total, SUM(a.costo_usd) AS inversion
FROM activos a
INNER JOIN categorias c ON c.id = a.categoria_id
GROUP BY c.nombre, a.estado
ORDER BY total DESC;

\echo '--- VERIFICACION DE INDICES ACTIVOS ---'
SELECT indexname, indexdef
FROM pg_indexes
WHERE tablename = 'activos'
ORDER BY indexname;
