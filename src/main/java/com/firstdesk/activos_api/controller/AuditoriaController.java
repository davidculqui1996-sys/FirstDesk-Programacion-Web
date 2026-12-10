package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.AuditoriaDTO;
import com.firstdesk.activos_api.service.AuditoriaSeguridadService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST de solo lectura para la bitácora de auditoría de seguridad.
 * Acceso restringido exclusivamente a ROLE_ADMIN en SecurityConfig.
 */
@RestController
@RequestMapping("/api/auditoria")
public class AuditoriaController {

    private final AuditoriaSeguridadService auditoriaService;

    public AuditoriaController(AuditoriaSeguridadService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public List<AuditoriaDTO> listarRecientes() {
        return auditoriaService.listarRecientes();
    }
}
