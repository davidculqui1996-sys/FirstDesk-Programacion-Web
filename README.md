# FirstDesk Social — Huancayo (Evaluación Final · Programación Web)

Aplicación web segura con impacto social desarrollada con **Spring Boot 4.1.2**, **Spring Security 7**, **Spring Data JPA / Hibernate**, **PostgreSQL 16 (Docker)**, **Redis 7** y **Bootstrap 5.3** para la asignatura **Programación Web (24UC00835, NRC-39411)** – Universidad Continental.

- **Estudiante:** David Alejandro Culqui Flores
- **Docente:** Ing. Christian Alonso Vega Cervantes
- **Problemática Social (Huancayo, Junín):** Reducción de la brecha digital estudiantil mediante la donación, reacondicionamiento y préstamo solidario de equipos TI y recursos educativos para estudiantes de bajos recursos en Huancayo, El Tambo, Chilca, Pilcomayo y San Agustín de Cajas.

---

## Arquitectura y Tablas Relacionadas (PostgreSQL 16)
1. `categorias` — Catálogo de recursos educativos y equipos TI solidarios (`CRUD` – solo `ROLE_ADMIN` modifica)
2. `areas` — Sedes educativas y centros de acopio en Huancayo (`CRUD` – solo `ROLE_ADMIN` modifica)
3. `activos` — Inventario solidario con estados (`Disponible`, `En Préstamo`, `En Reacondicionamiento`, `De Baja`), paginación y filtros indexados
4. `usuarios` — Cuentas autenticadas con contraseñas cifradas con **BCrypt** y roles RBAC (`ROLE_ADMIN`, `ROLE_VOLUNTARIO`, `ROLE_BENEFICIARIO`)
5. `solicitudes_prestamo` — Flujo de préstamo/devolución solidario con protección **anti-IDOR**
6. `auditoria_seguridad` — Bitácora de eventos de seguridad y **No Repudio** (logins, rechazos `403`, intentos IDOR y cambios de inventario)

## Seguridad Web Implementada (Unidad 4 · OWASP)
- **Autenticación y BCrypt:** Sesiones HTTP con cookies `HttpOnly` + `SameSite=Lax` y hashing BCrypt (costo 10, sal única).
- **Control de Acceso (RBAC / Zero Trust):** Política de mínimos privilegios validada en servidor para cada método HTTP y ruta.
- **Protección CSRF:** Cookie `XSRF-TOKEN` + cabecera `X-XSRF-TOKEN` validada por Spring Security.
- **Prevención XSS y SQL Injection:** Consultas JPQL parametrizadas, validación `@Valid`, escape HTML en frontend y cabecera **Content-Security-Policy (CSP)** sin scripts inline.
- **Protección anti-IDOR:** Un beneficiario solo puede ver o cancelar sus propias solicitudes; los intentos sobre registros ajenos retornan `403 Forbidden` y se registran en auditoría.
- **Cabeceras de Seguridad HTTP:** `Content-Security-Policy`, `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy` y `Permissions-Policy`.

## Credenciales de Prueba (Precargadas en `docker/init.sql`)
| Rol | Usuario | Contraseña | Permisos (Zero Trust) |
| :--- | :--- | :--- | :--- |
| **Administrador TIC** | `admin` | `AdminHy0#2026` | CRUD completo, gestión de préstamos y bitácora de auditoría |
| **Voluntario Social** | `voluntario` | `Voluntario#2026` | Registrar/editar recursos y aprobar/devolver préstamos (sin eliminar ni ver auditoría) |
| **Beneficiario 1 (Chilca)** | `estudiante` | `Estudiante#2026` | Ver catálogo, solicitar préstamos y consultar solo sus propias solicitudes |
| **Beneficiario 2 (Pilcomayo)** | `estudiante2` | `Estudiante#2026` | Cuenta adicional para validar aislamiento de datos y protección anti-IDOR |

---

## Cómo ejecutar el proyecto (Flujo Docker + Spring Boot)

### 1. Levantar PostgreSQL 16 y Redis 7 con Docker (crea todas las tablas desde `docker/init.sql`)
```powershell
docker compose up -d
docker compose ps
```

Verificar las 6 tablas y los hashes BCrypt en PostgreSQL:
```powershell
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "\dt"
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "SELECT id, username, rol, LEFT(password_hash, 25) AS bcrypt_hash FROM usuarios;"
```

### 2. Iniciar la aplicación Spring Boot
```powershell
.\mvnw spring-boot:run
```
*(O con Maven global instalado: `mvn spring-boot:run`)*

Abrir en el navegador: **`http://localhost:8081`** (redirige automáticamente a `/login.html`).

### 3. Reiniciar la base de datos en blanco (borrar y volver a crear tablas desde `docker/init.sql`)
```powershell
docker compose down -v
docker compose up -d
```

### 4. Ejecutar la suite de pruebas automatizadas (CRUD + RBAC + IDOR + CSRF + OWASP Headers)
```powershell
.\mvnw test
```

## Propiedad Intelectual y Licencias
Consulte el detalle completo de componentes de terceros y licencias open-source en [LICENSES.md](LICENSES.md).
