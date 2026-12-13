package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.GestionSolicitudRequest;
import com.firstdesk.activos_api.dto.SolicitudDTO;
import com.firstdesk.activos_api.dto.SolicitudRequest;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ForbiddenOperationException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.model.SolicitudPrestamo;
import com.firstdesk.activos_api.model.Usuario;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import com.firstdesk.activos_api.repository.SolicitudPrestamoRepository;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;

/**
 * Servicio de gestión de préstamos solidarios de equipos TI y recursos educativos en Huancayo.
 * Aplica control estricto de propiedad (prevención IDOR) y sincroniza el estado del inventario.
 */
@Service
public class SolicitudPrestamoService {

    private final SolicitudPrestamoRepository solicitudRepository;
    private final ActivoRepository activoRepository;
    private final AreaRepository areaRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaSeguridadService auditoriaService;

    public SolicitudPrestamoService(
        SolicitudPrestamoRepository solicitudRepository,
        ActivoRepository activoRepository,
        AreaRepository areaRepository,
        UsuarioRepository usuarioRepository,
        AuditoriaSeguridadService auditoriaService
    ) {
        this.solicitudRepository = solicitudRepository;
        this.activoRepository = activoRepository;
        this.areaRepository = areaRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Devuelve instituciones educativas y sedes ya registradas en Huancayo para autocompletar
     * el formulario de préstamos sin exponer datos personales de otros beneficiarios.
     */
    @Transactional(readOnly = true)
    public List<String> listarInstitucionesSugeridas() {
        TreeSet<String> instituciones = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        areaRepository.findAll().forEach(a -> {
            if (a.getNombre() != null && !a.getNombre().isBlank()) {
                instituciones.add(a.getNombre().trim());
            }
        });
        solicitudRepository.listarInstitucionesRegistradas().forEach(ie -> {
            if (ie != null && !ie.isBlank()) {
                instituciones.add(ie.trim());
            }
        });
        return List.copyOf(instituciones);
    }

    @Transactional(readOnly = true)
    public List<SolicitudDTO> listarParaUsuario(String username, String estado) {
        Usuario actual = buscarUsuario(username);
        String estadoFiltro = (estado != null && !estado.isBlank()) ? estado.trim() : null;
        if ("ROLE_BENEFICIARIO".equals(actual.getRol())) {
            return solicitudRepository.listarPorUsuarioDto(actual.getId(), estadoFiltro);
        }
        return solicitudRepository.listarTodasDto(estadoFiltro);
    }

    /**
     * Obtiene el detalle de una solicitud verificando que un beneficiario solo acceda a sus propios registros (anti-IDOR).
     */
    @Transactional(readOnly = true)
    public SolicitudDTO obtenerPorIdSeguro(Long id, String username, String ipOrigen) {
        Usuario actual = buscarUsuario(username);
        SolicitudDTO dto = solicitudRepository.findDtoById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Solicitud no encontrada con ID: " + id));

        if ("ROLE_BENEFICIARIO".equals(actual.getRol()) && !dto.usuarioId().equals(actual.getId())) {
            auditoriaService.registrar(
                actual.getUsername(),
                actual.getRol(),
                "IDOR_BLOQUEADO",
                "/api/solicitudes/" + id,
                "Intento de consulta no autorizada sobre solicitud de otro beneficiario (ID=" + id + ")",
                ipOrigen
            );
            throw new ForbiddenOperationException("Acceso denegado: solo puede consultar sus propias solicitudes.");
        }
        return dto;
    }

    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public SolicitudDTO crearSolicitud(SolicitudRequest req, String username, String ipOrigen) {
        Usuario solicitante = buscarUsuario(username);
        Activo activo = activoRepository.findDetalleById(req.activoId())
            .orElseThrow(() -> new ResourceNotFoundException("Recurso no encontrado con ID: " + req.activoId()));

        if (!"Disponible".equals(activo.getEstado())) {
            throw new BusinessRuleException(
                "El recurso '" + activo.getCodigoPatrimonial() + "' no está disponible actualmente (estado: " + activo.getEstado() + ")."
            );
        }

        if (solicitudRepository.existsByActivoIdAndEstadoIn(activo.getId(), List.of("Pendiente", "Aprobada"))) {
            throw new BusinessRuleException(
                "El recurso '" + activo.getCodigoPatrimonial() + "' ya tiene una solicitud en evaluación o préstamo activo. Seleccione otro equipo libre."
            );
        }

        // Regla por categoría: permite préstamos simultáneos de distintas categorías, pero no duplicar la misma
        if (solicitudRepository.existsByUsuarioIdAndActivoCategoriaIdAndEstadoIn(
            solicitante.getId(), activo.getCategoria().getId(), List.of("Pendiente", "Aprobada")
        )) {
            throw new BusinessRuleException(
                "Ya tienes un préstamo activo o solicitud pendiente en la categoría '"
                    + activo.getCategoria().getNombre()
                    + "'. Puedes solicitar recursos de otras categorías diferentes."
            );
        }

        // Límite solidario equitativo: máximo 3 recursos de diferentes categorías a la vez por usuario
        long activasUsuario = solicitudRepository.countByUsuarioIdAndEstadoIn(
            solicitante.getId(), List.of("Pendiente", "Aprobada")
        );
        if (activasUsuario >= 3) {
            throw new BusinessRuleException(
                "Has alcanzado el límite solidario de 3 recursos activos o en solicitud simultánea. Devuelve uno para solicitar otro."
            );
        }

        if (req.fechaDevolucionEstimada().isAfter(LocalDate.now().plusDays(180))) {
            throw new BusinessRuleException(
                "La fecha estimada de devolución no puede superar los 180 días (6 meses)."
            );
        }

        SolicitudPrestamo nueva = new SolicitudPrestamo();
        nueva.setActivo(activo);
        nueva.setUsuario(solicitante);
        nueva.setInstitucionEducativa(req.institucionEducativa().trim());
        nueva.setDistrito(req.distrito().trim());
        nueva.setMotivo(req.motivo().trim());
        nueva.setEstado("Pendiente");
        nueva.setFechaSolicitud(LocalDate.now());
        nueva.setFechaDevolucionEstimada(req.fechaDevolucionEstimada());

        SolicitudPrestamo guardada = solicitudRepository.save(nueva);

        auditoriaService.registrar(
            solicitante.getUsername(),
            solicitante.getRol(),
            "SOLICITUD_CREADA",
            "/api/solicitudes/" + guardada.getId(),
            "Solicitud creada para " + activo.getCodigoPatrimonial() + " (" + guardada.getInstitucionEducativa() + ")",
            ipOrigen
        );

        return solicitudRepository.findDtoById(guardada.getId()).orElseThrow();
    }

    /**
     * Permite a ADMIN o VOLUNTARIO aprobar, marcar como devuelta o rechazar una solicitud,
     * actualizando automáticamente la disponibilidad del equipo solidario.
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public SolicitudDTO gestionarEstado(Long id, GestionSolicitudRequest req, String username, String ipOrigen) {
        Usuario gestor = buscarUsuario(username);
        SolicitudPrestamo solicitud = solicitudRepository.findDetalleById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Solicitud no encontrada con ID: " + id));

        String nuevoEstado = req.estado().trim();
        String estadoActual = solicitud.getEstado();
        Activo activo = solicitud.getActivo();

        switch (nuevoEstado) {
            case "Aprobada" -> {
                if (!"Pendiente".equals(estadoActual)) {
                    throw new BusinessRuleException("Solo se pueden aprobar solicitudes en estado Pendiente.");
                }
                if (!"Disponible".equals(activo.getEstado())) {
                    throw new BusinessRuleException("El recurso ya no se encuentra Disponible.");
                }
                if (solicitudRepository.existsByUsuarioIdAndActivoCategoriaIdAndEstadoIn(
                    solicitud.getUsuario().getId(), activo.getCategoria().getId(), List.of("Aprobada")
                )) {
                    throw new BusinessRuleException(
                        "El beneficiario ya cuenta con un préstamo aprobado en la categoría '"
                            + activo.getCategoria().getNombre() + "'."
                    );
                }
                solicitud.setEstado("Aprobada");
                activo.setEstado("En Préstamo");
                activoRepository.save(activo);
            }
            case "Devuelta" -> {
                if (!"Aprobada".equals(estadoActual)) {
                    throw new BusinessRuleException("Solo se puede registrar devolución de préstamos en estado Aprobada.");
                }
                solicitud.setEstado("Devuelta");
                activo.setEstado("Disponible");
                activoRepository.save(activo);
            }
            case "Rechazada" -> {
                if (!"Pendiente".equals(estadoActual)) {
                    throw new BusinessRuleException("Solo se pueden rechazar solicitudes en estado Pendiente.");
                }
                solicitud.setEstado("Rechazada");
            }
            default -> throw new BusinessRuleException("Transición de estado no permitida: " + nuevoEstado);
        }

        String observacion = req.observacionGestion() != null ? req.observacionGestion().trim() : "";
        if (observacion.length() < 5) {
            throw new BusinessRuleException("Debe ingresar un concepto u observación de gestión de al menos 5 caracteres.");
        }
        solicitud.setObservacionGestion(observacion);
        solicitudRepository.save(solicitud);

        auditoriaService.registrar(
            gestor.getUsername(),
            gestor.getRol(),
            "SOLICITUD_GESTIONADA",
            "/api/solicitudes/" + id + "/estado",
            "Solicitud #" + id + " cambió de " + estadoActual + " a " + nuevoEstado + " (" + activo.getCodigoPatrimonial() + ")",
            ipOrigen
        );

        return solicitudRepository.findDtoById(id).orElseThrow();
    }

    /**
     * Cancela/elimina una solicitud respetando propiedad (anti-IDOR) y reglas de negocio.
     */
    @Transactional
    @CacheEvict(value = "estadisticasActivos", allEntries = true)
    public void eliminarSolicitud(Long id, String username, String ipOrigen) {
        Usuario actual = buscarUsuario(username);
        SolicitudPrestamo solicitud = solicitudRepository.findDetalleById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Solicitud no encontrada con ID: " + id));

        boolean esAdmin = "ROLE_ADMIN".equals(actual.getRol());
        boolean esPropietario = solicitud.getUsuario().getId().equals(actual.getId());

        if (!esAdmin && !esPropietario) {
            auditoriaService.registrar(
                actual.getUsername(),
                actual.getRol(),
                "IDOR_BLOQUEADO",
                "/api/solicitudes/" + id,
                "Intento de eliminación no autorizada sobre solicitud ajena (ID=" + id + ")",
                ipOrigen
            );
            throw new ForbiddenOperationException("Acceso denegado: no puede eliminar solicitudes de otros usuarios.");
        }

        if ("Aprobada".equals(solicitud.getEstado())) {
            throw new BusinessRuleException(
                "No se puede eliminar un préstamo activo (Aprobada). Registre primero la devolución del equipo."
            );
        }

        if (!esAdmin && !"Pendiente".equals(solicitud.getEstado())) {
            throw new BusinessRuleException("Solo puede cancelar solicitudes mientras estén en estado Pendiente.");
        }

        solicitudRepository.delete(solicitud);

        auditoriaService.registrar(
            actual.getUsername(),
            actual.getRol(),
            "SOLICITUD_ELIMINADA",
            "/api/solicitudes/" + id,
            "Solicitud #" + id + " eliminada/cancelada",
            ipOrigen
        );
    }

    private Usuario buscarUsuario(String username) {
        return usuarioRepository.findByUsernameIgnoreCase(username)
            .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado: " + username));
    }
}
