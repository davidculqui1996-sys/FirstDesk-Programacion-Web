# FirstDesk Web — Gestión de Activos TI (PA3)

Aplicación web CRUD desarrollada con **Spring Boot 4.1.2**, **Spring Data JPA / Hibernate**, **PostgreSQL 16 (Docker)** y **Redis 7 (caché NoSQL)** para la asignatura **Programación Web (NRC-39411)** – Universidad Continental.

- **Estudiante:** David Alejandro Culqui Flores
- **Docente:** Ing. Christian Alonso Vega Cervantes

## Tablas Relacionadas (CRUD completo)
1. `categorias` — Catálogo de categorías TI (`GET`, `POST`, `PUT`, `DELETE`)
2. `areas` — Áreas y ubicaciones (`GET`, `POST`, `PUT`, `DELETE`)
3. `activos` — Inventario principal con FKs `categoria_id` y `area_id`, paginación y filtros indexados

## Cómo ejecutar el proyecto

### 1. Levantar la base de datos con Docker (crea las tablas automáticamente desde `docker/init.sql`)
```powershell
docker compose up -d
docker compose ps
```

Verificar las tablas creadas en PostgreSQL:
```powershell
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "\dt"
```

### 2. Iniciar la aplicación Spring Boot
Con Maven instalado:
```powershell
mvn spring-boot:run
```
O usando el wrapper incluido en el proyecto (sin instalar Maven):
```powershell
.\mvnw spring-boot:run
```

Abrir en el navegador: **`http://localhost:8081`**

### 3. Reiniciar base de datos en blanco (borrar y volver a crear tablas desde `docker/init.sql`)
```powershell
docker compose down -v
docker compose up -d
```

### 4. Script de pruebas `EXPLAIN ANALYZE` (Antes vs. Después) y verificación Redis
```powershell
Get-Content .\scripts\benchmark_optimizacion.sql | docker exec -i firstdesk-postgres psql -U postgres -d firstdesk_db
docker exec -it firstdesk-redis redis-cli KEYS "firstdesk*"
```
