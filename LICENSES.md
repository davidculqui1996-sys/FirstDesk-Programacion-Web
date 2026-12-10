# Licencias de Software y Atribuciones — FirstDesk Social (Huancayo)

Este proyecto utiliza los siguientes frameworks, librerías y herramientas de código abierto:

## Licencia del Proyecto
- **FirstDesk Social — Huancayo** (David Alejandro Culqui Flores, 2026): **MIT License**.

## Componentes de Terceros

| Componente / Librería | Versión | Proveedor / Autor | Licencia | Uso en el Proyecto |
| :--- | :---: | :--- | :--- | :--- |
| **Spring Boot** (`webmvc`, `data-jpa`, `validation`, `cache`, `data-redis`) | 4.1.2 | Broadcom / Spring Team | Apache License 2.0 | Framework MVC, API REST, JPA, validación y caché |
| **Spring Security** (`spring-boot-starter-security`, `spring-security-test`) | 7.1.2 | Broadcom / Spring Team | Apache License 2.0 | Autenticación, BCrypt, control por roles y CSRF |
| **Hibernate ORM** | 7.4.x | Red Hat / Hibernate Community | Apache License 2.0 | Mapeo objeto-relacional y consultas parametrizadas |
| **PostgreSQL & JDBC Driver** (`postgres:16-alpine`) | 16 / 42.7.x | PostgreSQL Global Development Group | PostgreSQL License | Base de datos relacional en contenedor Docker |
| **Redis** (`redis:7-alpine`) | 7.x | Redis Ltd. / Contribuidores | RSALv2 / SSPLv1 (Lettuce: Apache 2.0) | Caché en memoria para indicadores y catálogos |
| **HikariCP** | Incluido en Boot 4 | Brett Wooldridge | Apache License 2.0 | Pool de conexiones JDBC |
| **Bootstrap** | 5.3.3 | The Bootstrap Authors | MIT License | Diseño responsive y componentes de interfaz |
| **H2 Database Engine** | Incluido en Boot 4 | H2 Group | MPL 2.0 / EPL 1.0 | Base de datos en memoria para pruebas automatizadas |
| **JUnit 5 & AssertJ** | Incluido en Boot 4 | JUnit Team / AssertJ | EPL 2.0 / Apache 2.0 | Pruebas unitarias y de integración |
| **OpenJDK / Eclipse Temurin** | 17 / 21 | Eclipse Adoptium | GPLv2 with Classpath Exception | Entorno de compilación y ejecución Java |
