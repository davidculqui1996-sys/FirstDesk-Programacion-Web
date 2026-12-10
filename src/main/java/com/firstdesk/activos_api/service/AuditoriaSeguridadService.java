package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.AuditoriaDTO;
import com.firstdesk.activos_api.model.AuditoriaSeguridad;
import com.firstdesk.activos_api.repository.AuditoriaSeguridadRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Servicio encargado de registrar eventos de seguridad y cambios críticos en la bitácora.
 * Implementa el principio de No Repudio y monitoreo continuo (Unidad 4).
 */
@Service
public class AuditoriaSeguridadService {

    private final AuditoriaSeguridadRepository auditoriaRepository;

    public AuditoriaSeguridadService(AuditoriaSeguridadRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(String usuario, String rol, String evento, String recurso, String detalle, String ipOrigen) {
        String userSafe = (usuario != null && !usuario.isBlank()) ? truncar(usuario, 60) : "anonimo";
        String rolSafe = (rol != null && !rol.isBlank()) ? truncar(rol, 40) : "SIN_ROL";
        AuditoriaSeguridad registro = new AuditoriaSeguridad(
            userSafe,
            rolSafe,
            truncar(evento, 60),
            truncar(recurso, 160),
            truncar(detalle, 300),
            truncar(ipOrigen != null ? ipOrigen : "local", 60)
        );
        auditoriaRepository.save(registro);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarDesdeContexto(String evento, String recurso, String detalle) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = "sistema";
        String rol = "SISTEMA";
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            username = auth.getName();
            rol = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("AUTENTICADO");
        }
        registrar(username, rol, evento, recurso, detalle, "aplicacion");
    }

    @Transactional(readOnly = true)
    public List<AuditoriaDTO> listarRecientes() {
        return auditoriaRepository.findTop50ByOrderByFechaHoraDesc().stream()
            .map(a -> new AuditoriaDTO(
                a.getId(),
                a.getUsuario(),
                a.getRol(),
                a.getEvento(),
                a.getRecurso(),
                a.getDetalle(),
                a.getIpOrigen(),
                a.getFechaHora()
            ))
            .toList();
    }

    private String truncar(String valor, int max) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.length() <= max ? limpio : limpio.substring(0, max);
    }
}
