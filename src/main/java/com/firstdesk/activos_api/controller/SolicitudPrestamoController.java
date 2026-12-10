package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.GestionSolicitudRequest;
import com.firstdesk.activos_api.dto.SolicitudDTO;
import com.firstdesk.activos_api.dto.SolicitudRequest;
import com.firstdesk.activos_api.service.SolicitudPrestamoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para solicitudes de préstamo solidario en Huancayo.
 * Implementa control de propiedad (anti-IDOR) y gestión de estados por rol RBAC.
 */
@RestController
@RequestMapping("/api/solicitudes")
public class SolicitudPrestamoController {

    private final SolicitudPrestamoService solicitudService;

    public SolicitudPrestamoController(SolicitudPrestamoService solicitudService) {
        this.solicitudService = solicitudService;
    }

    @GetMapping
    public List<SolicitudDTO> listar(
        @RequestParam(required = false) String estado,
        Authentication authentication
    ) {
        return solicitudService.listarParaUsuario(authentication.getName(), estado);
    }

    @GetMapping("/instituciones")
    public List<String> listarInstitucionesSugeridas() {
        return solicitudService.listarInstitucionesSugeridas();
    }

    @GetMapping("/{id}")
    public SolicitudDTO obtenerPorId(
        @PathVariable Long id,
        Authentication authentication,
        HttpServletRequest request
    ) {
        return solicitudService.obtenerPorIdSeguro(id, authentication.getName(), request.getRemoteAddr());
    }

    @PostMapping
    public ResponseEntity<SolicitudDTO> crear(
        @Valid @RequestBody SolicitudRequest request,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        SolicitudDTO creada = solicitudService.crearSolicitud(request, authentication.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{id}/estado")
    public SolicitudDTO gestionarEstado(
        @PathVariable Long id,
        @Valid @RequestBody GestionSolicitudRequest request,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        return solicitudService.gestionarEstado(id, request, authentication.getName(), httpRequest.getRemoteAddr());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
        @PathVariable Long id,
        Authentication authentication,
        HttpServletRequest httpRequest
    ) {
        solicitudService.eliminarSolicitud(id, authentication.getName(), httpRequest.getRemoteAddr());
        return ResponseEntity.noContent().build();
    }
}
