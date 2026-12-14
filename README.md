# FirstDesk Social — Huancayo
Link de youtube sustentacion: https://www.youtube.com/watch?v=qZmKRL-Eud8

**FirstDesk Social** es una aplicación web pensada para ayudar a estudiantes de bajos recursos de la provincia de **Huancayo, Junín** (Huancayo, El Tambo, Chilca, Pilcomayo y San Agustín de Cajas). La plataforma organiza la donación, el reacondicionamiento y el préstamo solidario de laptops, tablets, equipos de conectividad y kits educativos entre sedes escolares y centros comunitarios.

- **Desarrollado por:** David Alejandro Culqui Flores
- **Asignatura:** Programación Web (NRC-39411) — Universidad Continental
- **Tecnologías principales:** Java 17/21 · Spring Boot 4.1.2 · Spring Security 7 · Spring Data JPA · PostgreSQL 16 (Docker) · Redis 7 · Bootstrap 5.3

---

## Qué puedes hacer en la plataforma

- **Catálogo solidario de recursos:** registrar, buscar, filtrar y paginar equipos TI y materiales educativos. Incluye botón **Similar** y autocompletado para registrar lotes parecidos con sugerencia automática de código (`FDS-HYO-XXX`).
- **Préstamos solidarios con trazabilidad y equidad:** los estudiantes pueden solicitar equipos libres de **diferentes categorías** (por ejemplo, una laptop y un router 4G, hasta un máximo de 3 recursos simultáneos), evitando duplicar dos equipos de la misma categoría. Los recursos que ya tienen una solicitud en evaluación se marcan automáticamente como *Solicitud en revisión*. Al aprobarse con concepto obligatorio, el equipo cambia a `En Préstamo` y, al registrarse su devolución, vuelve automáticamente a `Disponible`.
- **Control de usuarios y aprobación de registros:** cualquier estudiante puede solicitar su registro desde la pantalla de inicio, pero su cuenta nace **pendiente** hasta que un Administrador la apruebe. Además, un Administrador puede crear directamente nuevos administradores, voluntarios o beneficiarios, cambiar roles o desactivar cuentas.
- **Accesibilidad y auditoría:** controles integrados de texto grande (`A+`) y `Alto Contraste`, junto con una bitácora de auditoría visible solo para el Administrador.

---

## Usuarios de prueba precargados

Al levantar Docker por primera vez, la base de datos se inicializa con cuatro cuentas listas para probar cada perfil (todas almacenadas internamente como hash **BCrypt** en PostgreSQL):

| Rol | Usuario | Contraseña | Perfil y permisos en el sistema |
| :--- | :--- | :--- | :--- |
| **Administrador TIC** (`ROLE_ADMIN`) | `admin` | `AdminHy0#2026` | **Acceso completo.** Gestiona inventario, categorías y sedes de Huancayo, aprueba/devuelve préstamos, **crea usuarios de cualquier rol (incluyendo otros admins)**, aprueba registros pendientes y consulta la Bitácora de Auditoría. |
| **Voluntario Social** (`ROLE_VOLUNTARIO`) | `voluntario` | `Voluntario#2026` | **Apoyo operativo.** Puede registrar y actualizar equipos solidarios, y aprobar, rechazar o registrar devoluciones de préstamos. No puede eliminar equipos, editar catálogos maestros, gestionar usuarios ni ver la auditoría. |
| **Beneficiario 1 — Chilca** (`ROLE_BENEFICIARIO`) | `estudiante` | `Estudiante#2026` | **Estudiante beneficiario.** Explora el catálogo, solicita préstamos de equipos disponibles y consulta o cancela únicamente sus propias solicitudes. |
| **Beneficiario 2 — Pilcomayo** (`ROLE_BENEFICIARIO`) | `estudiante2` | `Estudiante#2026` | **Segunda cuenta de beneficiario.** Útil para comprobar que un estudiante no puede consultar ni cancelar solicitudes de otro usuario (`403 Forbidden`). |

> **Nota sobre cuentas nuevas:** Si registras una cuenta nueva desde la pestaña *Registrar Beneficiario* en `/login.html`, quedará en estado **Pendiente**. Para poder iniciar sesión con ella, primero entra como `admin`, ve a la pestaña **Usuarios** y haz clic en **Aprobar**.

---

## Requisitos previos

Antes de empezar, asegúrate de tener abierto e instalado:
1. **Docker Desktop** (encendido y corriendo).
2. **Java 17 o Java 21** instalado.
3. **Maven** es opcional, porque el repositorio ya trae el *Maven Wrapper* (`mvnw.cmd` para Windows y `./mvnw` para Linux/macOS).

---

## Paso a paso para inicializar el proyecto

### Paso 1. Clonar el repositorio y entrar a la carpeta
```powershell
git clone https://github.com/davidculqui1996-sys/FirstDesk-Programacion-Web.git
cd FirstDesk-Programacion-Web
```

### Paso 2. Levantar PostgreSQL 16 y Redis 7 con Docker
Este comando descarga/levanta ambos contenedores y ejecuta automáticamente `docker/init.sql`, creando las **6 tablas** (`categorias`, `areas`, `activos`, `usuarios`, `solicitudes_prestamo` y `auditoria_seguridad`), sus índices y los datos iniciales de Huancayo:

```powershell
docker compose up -d
docker compose ps
```

Puertos configurados por defecto:
- **Aplicación web (Spring Boot):** `http://localhost:8081`
- **PostgreSQL 16 (`firstdesk_db`):** `localhost:5432`
- **Redis 7 (caché):** `localhost:16379` *(mapeado al puerto interno `6379` para evitar conflictos con los rangos reservados de Hyper-V en Windows)*

### Paso 3. Arrancar la aplicación Spring Boot
En **Windows (PowerShell)**:
```powershell
.\mvnw.cmd spring-boot:run
```

En **Linux o macOS**:
```bash
./mvnw spring-boot:run
```

Si ya tienes **Maven instalado globalmente**:
```powershell
mvn spring-boot:run
```

### Paso 4. Abrir la plataforma en el navegador
Entra a **`http://localhost:8081`**. Si no tienes sesión iniciada, el sistema te llevará automáticamente a la pantalla de inicio de sesión (`/login.html`).

---

## Comandos útiles para pruebas, verificación y mantenimiento

### Ver las 6 tablas creadas y verificar hashes BCrypt en PostgreSQL
```powershell
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "\dt"
docker exec -it firstdesk-postgres psql -U postgres -d firstdesk_db -c "SELECT id, username, rol, activo, LEFT(password_hash, 30) AS hash_bcrypt FROM usuarios ORDER BY id;"
```

### Comprobar que Redis está activo y cacheando indicadores
```powershell
docker exec -it firstdesk-redis redis-cli ping
docker exec -it firstdesk-redis redis-cli KEYS "firstdesk_social*"
```

### Ejecutar todas las pruebas automatizadas (12 tests de CRUD, roles, equidad por categoría y seguridad)
```powershell
.\mvnw.cmd test
```

### Ejecutar el script de optimización SQL (`EXPLAIN ANALYZE`)
```powershell
Get-Content .\scripts\benchmark_optimizacion.sql | docker exec -i firstdesk-postgres psql -U postgres -d firstdesk_db
```

### Detener los contenedores sin perder tus datos
```powershell
docker compose stop
```

### Reiniciar toda la base de datos en blanco desde cero
Si hiciste varias pruebas y quieres volver al estado inicial limpio de `docker/init.sql` (borra únicamente los volúmenes de los contenedores, nunca tu código):
```powershell
docker compose down -v
docker compose up -d
```

---

## Licencias de terceros
Todas las librerías y frameworks de código abierto utilizados en el proyecto están detallados en [LICENSES.md](LICENSES.md).
