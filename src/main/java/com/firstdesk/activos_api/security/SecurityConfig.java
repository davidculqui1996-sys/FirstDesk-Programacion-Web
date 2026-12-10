package com.firstdesk.activos_api.security;

import com.firstdesk.activos_api.service.AuditoriaSeguridadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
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
 * Configuración central de seguridad web (Spring Security) para FirstDesk Social - Huancayo.
 *
 * Controles aplicados según Unidad 4 y guía OWASP Top 10:
 * - Principio Zero Trust / Mínimos Privilegios (denegar por defecto + RBAC por endpoint y método HTTP).
 * - Cifrado fuerte de contraseñas con BCrypt (factor de costo 10).
 * - Protección CSRF mediante cookie XSRF-TOKEN y cabecera X-XSRF-TOKEN.
 * - Cabeceras de seguridad HTTP: CSP, X-Frame-Options: DENY, X-Content-Type-Options: nosniff,
 *   Referrer-Policy y Permissions-Policy.
 * - Registro de eventos en bitácora de auditoría (No Repudio) ante login, logout y accesos 403.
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
                        + "style-src 'self' https://cdn.jsdelivr.net 'unsafe-inline'; "
                        + "img-src 'self' data:; "
                        + "font-src 'self' https://cdn.jsdelivr.net; "
                        + "frame-ancestors 'none'; "
                        + "object-src 'none'; "
                        + "base-uri 'self'"
                ))
                .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy", "geolocation=(), microphone=(), camera=()"))
            )
            .authorizeHttpRequests(auth -> auth
                // Recursos públicos mínimos (pantalla de login y métricas agregadas sin datos personales)
                .requestMatchers("/login.html", "/login.js", "/style.css", "/favicon.ico", "/error").permitAll()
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

                // Bitácora de auditoría de seguridad: acceso exclusivo de ADMIN
                .requestMatchers("/api/auditoria/**").hasRole("ADMIN")

                // Principio Zero Trust: cualquier otro recurso requiere sesión autenticada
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
                    auditoriaService.registrar(
                        intentoUsuario != null ? intentoUsuario : "desconocido",
                        "NO_AUTENTICADO",
                        "LOGIN_FALLIDO",
                        "/api/auth/login",
                        "Intento de acceso con credenciales incorrectas o usuario inactivo",
                        obtenerIp(request)
                    );
                    escribirJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "{\"status\":401,\"error\":\"Unauthorized\",\"mensaje\":\"Usuario o contraseña incorrectos.\"}");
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
