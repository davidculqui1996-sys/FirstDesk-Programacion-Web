# FirstDesk Social — Huancayo

Plataforma web para la donación, reacondicionamiento y préstamo solidario de equipos TI y recursos educativos dirigida a estudiantes de bajos recursos en Huancayo, Junín.

Desarrollada con **Spring Boot 4.1.2**, **Spring Security 7**, **Spring Data JPA**, **PostgreSQL 16 (Docker)**, **Redis 7** y **Bootstrap 5.3**.

- **Autor:** David Alejandro Culqui Flores
- **Asignatura:** Programación Web (NRC-39411) – Universidad Continental

## Estructura de Base de Datos (`docker/init.sql`)
1. `categorias` — Catálogo de recursos educativos y equipos TI
2. `areas` — Sedes educativas y centros de acopio en Huancayo
3. `activos` — Inventario solidario con filtros indexados y paginación
4. `usuarios` — Cuentas autenticadas con contraseñas cifradas en BCrypt y roles (`ROLE_ADMIN`, `ROLE_VOLUNTARIO`, `ROLE_BENEFICIARIO`)
5. `solicitudes_prestamo` — Solicitudes y devoluciones con validación de propiedad por usuario
6. `auditoria_seguridad` — Registro de accesos y movimientos relevantes del sistema

## Cómo ejecutar el proyecto

### 1. Levantar PostgreSQL y Redis con Docker (crea las tablas desde `docker/init.sql`)
```powershell
docker compose up -d
docker compose ps
```

Verificar las tablas creadas:
```powershell
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "\dt"
```

### 2. Iniciar la aplicación Spring Boot
```powershell
.\mvnw.cmd spring-boot:run
```
*(En Linux/macOS: `./mvnw spring-boot:run` · Con Maven instalado globalmente: `mvn spring-boot:run`)*

- **Aplicación web:** `http://localhost:8081`
- **PostgreSQL 16:** `localhost:5432` (`firstdesk_db`)
- **Redis 7:** `localhost:16379` (mapeado al puerto interno `6379` del contenedor)

*(Las cuentas de acceso para evaluación se encuentran documentadas en el Manual de Usuario del Informe Final.)*

### 3. Reiniciar la base de datos en blanco desde `docker/init.sql`
```powershell
docker compose down -v
docker compose up -d
```

### 4. Ejecutar pruebas automatizadas
```powershell
.\mvnw.cmd test
```

## Licencias de Terceros
Ver detalle de librerías y licencias en [LICENSES.md](LICENSES.md).
