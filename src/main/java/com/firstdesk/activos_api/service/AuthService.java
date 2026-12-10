package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.RegistroUsuarioRequest;
import com.firstdesk.activos_api.dto.ResumenPublicoDTO;
import com.firstdesk.activos_api.dto.UsuarioInfoDTO;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Usuario;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import com.firstdesk.activos_api.repository.SolicitudPrestamoRepository;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Servicio de autenticación, consulta de perfil y auto-registro seguro de beneficiarios.
 * Aplica cifrado BCrypt y asignación obligatoria de ROLE_BENEFICIARIO en registro público.
 */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final ActivoRepository activoRepository;
    private final AreaRepository areaRepository;
    private final SolicitudPrestamoRepository solicitudRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaSeguridadService auditoriaService;

    public AuthService(
        UsuarioRepository usuarioRepository,
        ActivoRepository activoRepository,
        AreaRepository areaRepository,
        SolicitudPrestamoRepository solicitudRepository,
        PasswordEncoder passwordEncoder,
        AuditoriaSeguridadService auditoriaService
    ) {
        this.usuarioRepository = usuarioRepository;
        this.activoRepository = activoRepository;
        this.areaRepository = areaRepository;
        this.solicitudRepository = solicitudRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public UsuarioInfoDTO obtenerPerfilPorUsername(String username) {
        Usuario u = usuarioRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado: " + username));
        return toInfoDto(u);
    }

    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public UsuarioInfoDTO registrarBeneficiario(RegistroUsuarioRequest req, String ipOrigen) {
        String username = req.username().trim().toLowerCase();
        String email = req.email().trim().toLowerCase();

        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("El nombre de usuario '" + username + "' ya está registrado.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("El correo electrónico '" + email + "' ya se encuentra en uso.");
        }

        // Principio Zero Trust / Prevención de Escalación de Privilegios:
        // Todo registro público nace exclusivamente con ROLE_BENEFICIARIO y contraseña hasheada con BCrypt.
        Usuario nuevo = new Usuario(
            username,
            passwordEncoder.encode(req.password()),
            req.nombreCompleto().trim(),
            email,
            req.distrito().trim(),
            "ROLE_BENEFICIARIO"
        );
        Usuario guardado = usuarioRepository.save(nuevo);

        auditoriaService.registrar(
            guardado.getUsername(),
            guardado.getRol(),
            "REGISTRO_USUARIO",
            "/api/auth/registro",
            "Nuevo beneficiario registrado en distrito: " + guardado.getDistrito(),
            ipOrigen
        );

        return toInfoDto(guardado);
    }

    @Transactional(readOnly = true)
    public ResumenPublicoDTO obtenerResumenPublico() {
        long total = activoRepository.count();
        long disponibles = activoRepository.countByEstado("Disponible");
        long sedes = areaRepository.count();
        long prestamos = solicitudRepository.countByEstado("Aprobada") + solicitudRepository.countByEstado("Devuelta");
        return new ResumenPublicoDTO(
            total,
            disponibles,
            sedes,
            prestamos,
            activoRepository.sumarInversionTotal()
        );
    }

    public static UsuarioInfoDTO toInfoDto(Usuario u) {
        String etiqueta = switch (u.getRol()) {
            case "ROLE_ADMIN" -> "Administrador TIC";
            case "ROLE_VOLUNTARIO" -> "Voluntario Social";
            default -> "Beneficiario";
        };
        return new UsuarioInfoDTO(
            u.getId(),
            u.getUsername(),
            u.getNombreCompleto(),
            u.getEmail(),
            u.getDistrito(),
            u.getRol(),
            etiqueta
        );
    }
}
