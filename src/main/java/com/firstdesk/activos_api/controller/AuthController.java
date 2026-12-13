package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.RegistroUsuarioRequest;
import com.firstdesk.activos_api.dto.ResumenPublicoDTO;
import com.firstdesk.activos_api.dto.UsuarioInfoDTO;
import com.firstdesk.activos_api.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controlador de identidad, registro seguro de beneficiarios y resumen público de impacto social.
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Devuelve los datos del usuario autenticado (sin exponer contraseñas ni hashes).
     * Si la cuenta fue desactivada mientras mantenía sesión abierta, invalida la sesión al instante.
     */
    @GetMapping("/api/auth/me")
    public ResponseEntity<?> obtenerUsuarioActual(Authentication authentication, HttpServletRequest request) {
        UsuarioInfoDTO perfil = authService.obtenerPerfilPorUsername(authentication.getName());
        if (!perfil.activo()) {
            HttpSession session = request.getSession(false);
            if (session != null) {
                session.invalidate();
            }
            SecurityContextHolder.clearContext();
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of(
                    "status", 401,
                    "error", "Unauthorized",
                    "mensaje", "Su cuenta fue desactivada por un administrador."
                ));
        }
        return ResponseEntity.ok(perfil);
    }

    /**
     * Registro público para nuevos estudiantes o docentes beneficiarios en Huancayo.
     * El servidor asigna siempre ROLE_BENEFICIARIO y cifra la contraseña con BCrypt.
     */
    @PostMapping("/api/auth/registro")
    public ResponseEntity<UsuarioInfoDTO> registrar(
        @Valid @RequestBody RegistroUsuarioRequest request,
        HttpServletRequest httpRequest
    ) {
        String ip = extraerIp(httpRequest);
        UsuarioInfoDTO creado = authService.registrarBeneficiario(request, ip);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    /**
     * Métricas agregadas sin información personal para la portada de acceso.
     */
    @GetMapping("/api/publico/resumen")
    public ResumenPublicoDTO obtenerResumenPublico() {
        return authService.obtenerResumenPublico();
    }

    private String extraerIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
