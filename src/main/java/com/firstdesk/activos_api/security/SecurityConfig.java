package com.firstdesk.activos_api.security;

import com.firstdesk.activos_api.service.AuditoriaSeguridadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Configuración de Spring Security para FirstDesk Social - Huancayo.
 * Define autenticación de sesiones, cifrado BCrypt, permisos por rol,
 * protección CSRF, cabeceras HTTP de seguridad y registro de auditoría.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final AuditoriaSeguridadService auditoriaService;

    public SecurityConfig(AuditoriaSeguridadService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        http
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                .csrfTokenRequestHandler(csrfHandler)
            )
            .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
            .headers(headers -> headers
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(frame -> frame.deny())
                .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; "
                        + "script-src 'self' https://cdn.jsdelivr.net; "
                        + "style-src 'self' https://cdn.jsdelivr.net https://fonts.googleapis.com 'unsafe-inline'; "
                        + "img-src 'self' data:; "
                        + "font-src 'self' https://cdn.jsdelivr.net https://fonts.gstatic.com; "
                        + "frame-ancestors 'none'; "
                        + "object-src 'none'; "
                        + "base-uri 'self'"
                ))
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", "geolocation=(), microphone=(), camera=()"))
            )
            .authorizeHttpRequests(auth -> auth
                // Recursos públicos mínimos (pantalla de login, imagen de fondo y métricas agregadas sin datos personales)
                .requestMatchers("/login.html", "/login.js", "/style.css", "/img/**", "/favicon.ico", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/publico/resumen").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/registro").permitAll()

                // Lectura del catálogo solidario y sedes de Huancayo: cualquier usuario autenticado
                .requestMatchers(HttpMethod.GET, "/api/activos/**", "/api/categorias/**", "/api/areas/**")
                    .hasAnyRole("ADMIN", "VOLUNTARIO", "BENEFICIARIO")

                // Registro y edición de recursos solidarios: ADMIN y VOLUNTARIO
                .requestMatchers(HttpMethod.POST, "/api/activos/**").hasAnyRole("ADMIN", "VOLUNTARIO")
                .requestMatchers(HttpMethod.PUT, "/api/activos/**").hasAnyRole("ADMIN", "VOLUNTARIO")

                // Eliminación de recursos y administración de catálogos maestros: solo ADMIN
                .requestMatchers(HttpMethod.DELETE, "/api/activos/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/categorias/**", "/api/areas/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/categorias/**", "/api/areas/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/categorias/**", "/api/areas/**").hasRole("ADMIN")

                // Solicitudes de préstamo solidario: consulta y creación autenticada (anti-IDOR en servicio)
                .requestMatchers(HttpMethod.GET, "/api/solicitudes/**").hasAnyRole("ADMIN", "VOLUNTARIO", "BENEFICIARIO")
                .requestMatchers(HttpMethod.POST, "/api/solicitudes/**").hasAnyRole("ADMIN", "VOLUNTARIO", "BENEFICIARIO")
                .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/*/estado").hasAnyRole("ADMIN", "VOLUNTARIO")
                .requestMatchers(HttpMethod.DELETE, "/api/solicitudes/**").hasAnyRole("ADMIN", "BENEFICIARIO")

                // Bitácora de auditoría y gestión de usuarios: acceso exclusivo de ADMIN
                .requestMatchers("/api/auditoria/**", "/api/usuarios/**").hasRole("ADMIN")

                // Cualquier otra ruta requiere autenticación
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/login.html")
                .loginProcessingUrl("/api/auth/login")
                .successHandler((request, response, authentication) -> {
                    String rol = extraerRol(authentication);
                    auditoriaService.registrar(
                        authentication.getName(),
                        rol,
                        "LOGIN_EXITOSO",
                        "/api/auth/login",
                        "Inicio de sesión verificado correctamente",
                        obtenerIp(request)
                    );
                    escribirJson(response, HttpServletResponse.SC_OK,
                        "{\"ok\":true,\"username\":\"" + escaparJson(authentication.getName())
                            + "\",\"rol\":\"" + escaparJson(rol) + "\"}");
                })
                .failureHandler((request, response, exception) -> {
                    String intentoUsuario = request.getParameter("username");
                    boolean cuentaDeshabilitada = exception instanceof DisabledException
                        || exception.getCause() instanceof DisabledException;
                    String evento = cuentaDeshabilitada ? "LOGIN_CUENTA_PENDIENTE" : "LOGIN_FALLIDO";
                    String mensaje = cuentaDeshabilitada
                        ? "Tu cuenta está pendiente de aprobación por un administrador o fue desactivada."
                        : "Usuario o contraseña incorrectos.";
                    auditoriaService.registrar(
                        intentoUsuario != null ? intentoUsuario : "desconocido",
                        "NO_AUTENTICADO",
                        evento,
                        "/api/auth/login",
                        cuentaDeshabilitada
                            ? "Intento de ingreso con cuenta pendiente de aprobación o desactivada"
                            : "Intento de acceso con credenciales incorrectas",
                        obtenerIp(request)
                    );
                    escribirJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"" + escaparJson(mensaje) + "\"}");
                })
            )
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request, response, authentication) -> {
                    if (authentication != null) {
                        auditoriaService.registrar(
                            authentication.getName(),
                            extraerRol(authentication),
                            "LOGOUT",
                            "/api/auth/logout",
                            "Cierre de sesión seguro",
                            obtenerIp(request)
                        );
                    }
                    escribirJson(response, HttpServletResponse.SC_OK, "{\"ok\":true,\"mensaje\":\"Sesión cerrada.\"}");
                })
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, authException) -> {
                    if (request.getRequestURI().startsWith("/api/")) {
                        escribirJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                            "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"Debe iniciar sesión para acceder a este recurso.\"}");
                    } else {
                        response.sendRedirect("/login.html");
                    }
                })
                .accessDeniedHandler((request, response, accessDeniedException) -> {
                    Authentication auth = (Authentication) request.getUserPrincipal();
                    String user = auth != null ? auth.getName() : "anonimo";
                    String rol = auth != null ? extraerRol(auth) : "SIN_ROL";
                    auditoriaService.registrar(
                        user,
                        rol,
                        "ACCESO_DENEGADO_403",
                        request.getMethod() + " " + request.getRequestURI(),
                        "Intento de operación restringida por política RBAC o validación CSRF",
                        obtenerIp(request)
                    );
                    escribirJson(response, HttpServletResponse.SC_FORBIDDEN,
                        "{\"status\":403,\"error\":\"Forbidden\",\"mensaje\":\"Acceso denegado: no cuenta con permisos suficientes para esta operación.\"}");
                })
            );

        return http.build();
    }

    private String extraerRol(Authentication auth) {
        return auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .findFirst()
            .orElse("SIN_ROL");
    }

    private String obtenerIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void escribirJson(HttpServletResponse response, int status, String json) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(json);
    }

    private String escaparJson(String valor) {
        if (valor == null) return "";
        return valor.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
