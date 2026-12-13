package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.CrearUsuarioAdminRequest;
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

import java.util.List;

/**
 * Servicio de identidad, registro de beneficiarios con aprobación administrativa
 * y administración de usuarios y roles.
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

    /**
     * Registro público de beneficiarios. La cuenta nace inactiva hasta ser aprobada por un administrador.
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public UsuarioInfoDTO registrarBeneficiario(RegistroUsuarioRequest req, String ipOrigen) {
        String username = req.username().trim().toLowerCase();
        String email = req.email().trim().toLowerCase();

        validarUnicidad(username, email);

        Usuario nuevo = new Usuario(
            username,
            passwordEncoder.encode(req.password()),
            req.nombreCompleto().trim(),
            email,
            req.distrito().trim(),
            "ROLE_BENEFICIARIO"
        );
        nuevo.setActivo(Boolean.FALSE);
        Usuario guardado = usuarioRepository.save(nuevo);

        auditoriaService.registrar(
            guardado.getUsername(),
            guardado.getRol(),
            "REGISTRO_PENDIENTE",
            "/api/auth/registro",
            "Solicitud de cuenta beneficiario pendiente de aprobación (" + guardado.getDistrito() + ")",
            ipOrigen
        );

        return toInfoDto(guardado);
    }

    @Transactional(readOnly = true)
    public List<UsuarioInfoDTO> listarUsuarios(Boolean activoFiltro) {
        List<Usuario> usuarios = (activoFiltro == null)
            ? usuarioRepository.findAllByOrderByActivoAscIdDesc()
            : usuarioRepository.findByActivoOrderByIdDesc(activoFiltro);
        return usuarios.stream().map(AuthService::toInfoDto).toList();
    }

    /**
     * Crea una cuenta directamente habilitada desde el panel de administración (permite crear ADMIN, VOLUNTARIO o BENEFICIARIO).
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public UsuarioInfoDTO crearUsuarioPorAdmin(CrearUsuarioAdminRequest req, String adminUsername, String ipOrigen) {
        String username = req.username().trim().toLowerCase();
        String email = req.email().trim().toLowerCase();

        validarUnicidad(username, email);

        Usuario nuevo = new Usuario(
            username,
            passwordEncoder.encode(req.password()),
            req.nombreCompleto().trim(),
            email,
            req.distrito().trim(),
            req.rol().trim()
        );
        nuevo.setActivo(Boolean.TRUE);
        Usuario guardado = usuarioRepository.save(nuevo);

        auditoriaService.registrar(
            adminUsername,
            "ROLE_ADMIN",
            "USUARIO_CREADO_ADMIN",
            "/api/usuarios/" + guardado.getId(),
            "Cuenta creada y habilitada: " + guardado.getUsername() + " (" + guardado.getRol() + ")",
            ipOrigen
        );

        return toInfoDto(guardado);
    }

    /**
     * Aprueba/habilita o desactiva una cuenta existente. Impide que el administrador se desactive a sí mismo.
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public UsuarioInfoDTO cambiarEstadoUsuario(Long id, boolean activo, String adminUsername, String ipOrigen) {
        Usuario objetivo = usuarioRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        if (!activo && objetivo.getUsername().equalsIgnoreCase(adminUsername)) {
            throw new BusinessRuleException("No puede desactivar su propia cuenta de administrador activa.");
        }

        objetivo.setActivo(activo);
        Usuario guardado = usuarioRepository.save(objetivo);

        auditoriaService.registrar(
            adminUsername,
            "ROLE_ADMIN",
            activo ? "USUARIO_APROBADO" : "USUARIO_DESACTIVADO",
            "/api/usuarios/" + id + "/estado",
            "Cuenta " + guardado.getUsername() + (activo ? " aprobada/habilitada" : " desactivada"),
            ipOrigen
        );

        return toInfoDto(guardado);
    }

    /**
     * Permite a un administrador cambiar el rol de un usuario existente (sin degradar su propia cuenta).
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public UsuarioInfoDTO cambiarRolUsuario(Long id, String nuevoRol, String adminUsername, String ipOrigen) {
        Usuario objetivo = usuarioRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        String rolLimpio = nuevoRol.trim();
        if (objetivo.getUsername().equalsIgnoreCase(adminUsername) && !"ROLE_ADMIN".equals(rolLimpio)) {
            throw new BusinessRuleException("No puede quitar el rol Administrador a su propia cuenta.");
        }

        String rolAnterior = objetivo.getRol();
        objetivo.setRol(rolLimpio);
        Usuario guardado = usuarioRepository.save(objetivo);

        auditoriaService.registrar(
            adminUsername,
            "ROLE_ADMIN",
            "ROL_ACTUALIZADO",
            "/api/usuarios/" + id + "/rol",
            "Rol de " + guardado.getUsername() + " cambiado de " + rolAnterior + " a " + rolLimpio,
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

    private void validarUnicidad(String username, String email) {
        if (usuarioRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessRuleException("El nombre de usuario '" + username + "' ya está registrado.");
        }
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessRuleException("El correo electrónico '" + email + "' ya se encuentra en uso.");
        }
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
            etiqueta,
            Boolean.TRUE.equals(u.getActivo()),
            u.getCreadoEn()
        );
    }
}
