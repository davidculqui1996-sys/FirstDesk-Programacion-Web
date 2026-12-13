package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.CrearUsuarioAdminRequest;
import com.firstdesk.activos_api.dto.EstadoUsuarioRequest;
import com.firstdesk.activos_api.dto.RolUsuarioRequest;
import com.firstdesk.activos_api.dto.UsuarioInfoDTO;
import com.firstdesk.activos_api.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST exclusivo de ROLE_ADMIN para crear usuarios de cualquier rol,
 * aprobar cuentas registradas y gestionar roles o estados de acceso.
 */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioAdminController {

    private final AuthService authService;

    public UsuarioAdminController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping
    public List<UsuarioInfoDTO> listar(@RequestParam(required = false) Boolean activo) {
        return authService.listarUsuarios(activo);
    }

    @PostMapping
    public ResponseEntity<UsuarioInfoDTO> crearUsuario(
        @Valid @RequestBody CrearUsuarioAdminRequest request,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        UsuarioInfoDTO creado = authService.crearUsuarioPorAdmin(
            request,
            authentication.getName(),
            httpRequest.getRemoteAddr()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PatchMapping("/{id}/estado")
    public UsuarioInfoDTO actualizarEstado(
        @PathVariable Long id,
        @Valid @RequestBody EstadoUsuarioRequest request,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        return authService.cambiarEstadoUsuario(
            id,
            Boolean.TRUE.equals(request.activo()),
            authentication.getName(),
            httpRequest.getRemoteAddr()
        );
    }

    @PatchMapping("/{id}/rol")
    public UsuarioInfoDTO actualizarRol(
        @PathVariable Long id,
        @Valid @RequestBody RolUsuarioRequest request,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        return authService.cambiarRolUsuario(
            id,
            request.rol(),
            authentication.getName(),
            httpRequest.getRemoteAddr()
        );
    }
}
