# Licencias de Software y Propiedad Intelectual — FirstDesk Social (Huancayo)

En cumplimiento de la competencia **Ética y Responsabilidad Profesional** (criterio 7.3: respeto y reconocimiento a la propiedad intelectual de terceros), este proyecto documenta todas las librerías, frameworks, motores de base de datos e imágenes de contenedor de terceros utilizadas en **FirstDesk Social — Huancayo**.

## 1. Licencia del Proyecto Propio
- **FirstDesk Social — Huancayo** (código fuente desarrollado por David Alejandro Culqui Flores, Universidad Continental, 2026): distribuido bajo **MIT License** con fines académicos y de transferencia comunitaria sin fines de lucro.

## 2. Componentes y Librerías de Terceros

| Componente / Librería | Versión | Proveedor / Autor | Licencia | Uso en el Proyecto |
| :--- | :---: | :--- | :--- | :--- |
| **Spring Boot** (`spring-boot-starter-webmvc`, `data-jpa`, `validation`, `cache`, `data-redis`) | 4.1.2 | Broadcom / Spring Team | Apache License 2.0 | Framework MVC, API REST, JPA, validación y caché |
| **Spring Security** (`spring-boot-starter-security`, `spring-security-test`) | 7.1.2 | Broadcom / Spring Team | Apache License 2.0 | Autenticación, BCrypt, RBAC, CSRF y cabeceras HTTP seguras |
| **Hibernate ORM** | 7.4.x | Red Hat / Hibernate Community | Apache License 2.0 | Mapeo objeto-relacional (ORM) y consultas JPQL parametrizadas |
| **PostgreSQL & JDBC Driver** (`postgres:16-alpine`, `org.postgresql:postgresql`) | 16 / 42.7.x | PostgreSQL Global Development Group | PostgreSQL License (BSD-like) | Base de datos relacional persistente en contenedor Docker |
| **Redis** (`redis:7-alpine`) | 7.x | Redis Ltd. / Contribuidores | RSALv2 / SSPLv1 / BSD-3 (clientes Lettuce: Apache 2.0) | Caché NoSQL en memoria para métricas e indicadores sociales |
| **HikariCP** | Incluido en Boot 4 | Brett Wooldridge | Apache License 2.0 | Pool optimizado de conexiones JDBC |
| **Bootstrap** (`bootstrap.min.css`, `bootstrap.bundle.min.js`) | 5.3.3 | The Bootstrap Authors | MIT License | Diseño web responsive y componentes accesibles |
| **H2 Database Engine** (`com.h2database:h2`) | Incluido en Boot 4 | H2 Group | MPL 2.0 / EPL 1.0 | Base de datos en memoria para ejecución de pruebas automatizadas |
| **JUnit 5 & AssertJ** | Incluido en Boot 4 | JUnit Team / AssertJ | EPL 2.0 / Apache 2.0 | Pruebas unitarias, de integración CRUD y de seguridad (MockMvc) |
| **OpenJDK / Eclipse Temurin** | 17 / 21 | Eclipse Adoptium | GPLv2 with Classpath Exception | Entorno de compilación y ejecución Java |

## 3. Estándares y Referencias Técnicas Consultadas
- **OWASP Top 10 (2021)** y **OWASP Application Security Verification Standard (ASVS)** — Controles contra Injection (A03), Broken Access Control / IDOR (A01), Cryptographic Failures (A02), Security Misconfiguration (A05) y Security Logging & Monitoring Failures (A09).
- **W3C WCAG 2.1 (Nivel AA)** — Pautas de accesibilidad web aplicadas (etiquetas semánticas, contraste de color, modo alto contraste y ampliación tipográfica).
- **Ley N.° 29733 — Ley de Protección de Datos Personales (Perú)** — Principios de minimización de datos, consentimiento y seguridad en el tratamiento de datos de beneficiarios.
