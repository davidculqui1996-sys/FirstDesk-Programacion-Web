package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.ActivoDTO;
import com.firstdesk.activos_api.dto.ActivoRequest;
import com.firstdesk.activos_api.dto.EstadisticasDTO;
import com.firstdesk.activos_api.dto.SugerenciasCatalogoDTO;
import com.firstdesk.activos_api.dto.SugerenciasCatalogoDTO.PlantillaEquipoDTO;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.model.Area;
import com.firstdesk.activos_api.model.Categoria;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import com.firstdesk.activos_api.repository.CategoriaRepository;
import com.firstdesk.activos_api.repository.SolicitudPrestamoRepository;
import com.firstdesk.activos_api.repository.UsuarioRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Servicio de negocio para el inventario de equipos TI y recursos educativos solidarios.
 * Integra consultas JPA optimizadas, caché Redis e historial de auditoría.
 */
@Service
public class ActivoService {

    private final ActivoRepository activoRepository;
    private final CategoriaRepository categoriaRepository;
    private final AreaRepository areaRepository;
    private final SolicitudPrestamoRepository solicitudRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuditoriaSeguridadService auditoriaService;

    public ActivoService(
        ActivoRepository activoRepository,
        CategoriaRepository categoriaRepository,
        AreaRepository areaRepository,
        SolicitudPrestamoRepository solicitudRepository,
        UsuarioRepository usuarioRepository,
        AuditoriaSeguridadService auditoriaService
    ) {
        this.activoRepository = activoRepository;
        this.categoriaRepository = categoriaRepository;
        this.areaRepository = areaRepository;
        this.solicitudRepository = solicitudRepository;
        this.usuarioRepository = usuarioRepository;
        this.auditoriaService = auditoriaService;
    }

    @Transactional(readOnly = true)
    public Page<ActivoDTO> buscarActivos(
        String estado,
        Long categoriaId,
        Long areaId,
        String q,
        int page,
        int size,
        String sortBy,
        String direction
    ) {
        return buscarActivos(estado, categoriaId, areaId, q, false, page, size, sortBy, direction);
    }

    @Transactional(readOnly = true)
    public Page<ActivoDTO> buscarActivos(
        String estado,
        Long categoriaId,
        Long areaId,
        String q,
        boolean soloLibres,
        int page,
        int size,
        String sortBy,
        String direction
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 5), 100);
        String campoOrden = validarCampoOrden(sortBy);
        Sort sort = "asc".equalsIgnoreCase(direction)
            ? Sort.by(campoOrden).ascending()
            : Sort.by(campoOrden).descending();
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        String estadoFiltro = (estado != null && !estado.isBlank()) ? estado.trim() : null;
        String patron = (q != null && !q.isBlank()) ? q.trim().toLowerCase() + "%" : null;

        return activoRepository.buscarOptimizado(estadoFiltro, categoriaId, areaId, patron, soloLibres, pageable);
    }

    @Transactional(readOnly = true)
    public SugerenciasCatalogoDTO obtenerSugerenciasCatalogo() {
        List<String> marcas = activoRepository.listarMarcasDistintas();
        Map<String, PlantillaEquipoDTO> unicos = new LinkedHashMap<>();
        for (PlantillaEquipoDTO p : activoRepository.listarPlantillasEquipos()) {
            if (p.equipo() != null && !p.equipo().isBlank()) {
                unicos.putIfAbsent(p.equipo().trim().toLowerCase(), p);
            }
        }
        return new SugerenciasCatalogoDTO(
            calcularSiguienteCodigo(activoRepository.listarCodigosPatrimoniales()),
            marcas,
            List.copyOf(unicos.values())
        );
    }

    private String calcularSiguienteCodigo(List<String> codigos) {
        Pattern pattern = Pattern.compile("^FDS-HYO-(\\d+)$", Pattern.CASE_INSENSITIVE);
        int max = 0;
        for (String c : codigos) {
            if (c == null) continue;
            Matcher m = pattern.matcher(c.trim());
            if (m.matches()) {
                try {
                    max = Math.max(max, Integer.parseInt(m.group(1)));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return String.format("FDS-HYO-%03d", max + 1);
    }

    @Transactional(readOnly = true)
    public ActivoDTO obtenerPorId(Long id) {
        return activoRepository.findDtoById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Recurso no encontrado con ID: " + id));
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "estadisticasActivos", allEntries = true),
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "areas", allEntries = true)
    })
    public ActivoDTO crearActivo(ActivoRequest request) {
        String codigo = request.codigoPatrimonial().trim().toUpperCase();
        if (activoRepository.existsByCodigoPatrimonialIgnoreCase(codigo)) {
            throw new BusinessRuleException("Ya existe un recurso con el código de inventario: " + codigo);
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + request.categoriaId()));
        if (!Boolean.TRUE.equals(categoria.getActivo())) {
            throw new BusinessRuleException("La categoría '" + categoria.getNombre() + "' está inactiva y no admite nuevos recursos.");
        }
        Area area = areaRepository.findById(request.areaId())
            .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con ID: " + request.areaId()));

        Activo activo = new Activo();
        aplicarCampos(activo, request, codigo, categoria, area);
        Activo guardado = activoRepository.save(activo);

        auditoriaService.registrarDesdeContexto(
            "CREAR_RECURSO",
            "/api/activos/" + guardado.getId(),
            "Recurso registrado: " + codigo + " - " + guardado.getEquipo()
        );

        return toDto(guardado, categoria, area);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "estadisticasActivos", allEntries = true),
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "areas", allEntries = true)
    })
    public ActivoDTO actualizarActivo(Long id, ActivoRequest request) {
        Activo activo = activoRepository.findDetalleById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Recurso no encontrado con ID: " + id));

        String codigo = request.codigoPatrimonial().trim().toUpperCase();
        if (activoRepository.existsByCodigoPatrimonialIgnoreCaseAndIdNot(codigo, id)) {
            throw new BusinessRuleException("Ya existe otro recurso con el código de inventario: " + codigo);
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + request.categoriaId()));
        if (!Boolean.TRUE.equals(categoria.getActivo()) && !categoria.getId().equals(activo.getCategoria().getId())) {
            throw new BusinessRuleException("La categoría '" + categoria.getNombre() + "' está inactiva.");
        }
        Area area = areaRepository.findById(request.areaId())
            .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con ID: " + request.areaId()));

        String estadoNuevo = request.estado().trim();
        if (solicitudRepository.existsByActivoIdAndEstadoIn(id, List.of("Aprobada"))
            && !"En Préstamo".equals(estadoNuevo)) {
            throw new BusinessRuleException(
                "Este recurso tiene un préstamo activo. Registre primero la devolución en 'Préstamos Solidarios' antes de cambiar su estado."
            );
        }
        if (solicitudRepository.existsByActivoIdAndEstadoIn(id, List.of("Pendiente"))
            && !"Disponible".equals(estadoNuevo)) {
            throw new BusinessRuleException(
                "Este recurso tiene una solicitud pendiente en evaluación. Resuelva primero la solicitud antes de cambiar su estado."
            );
        }

        aplicarCampos(activo, request, codigo, categoria, area);
        Activo actualizado = activoRepository.save(activo);

        auditoriaService.registrarDesdeContexto(
            "EDITAR_RECURSO",
            "/api/activos/" + id,
            "Recurso actualizado: " + codigo + " (" + actualizado.getEstado() + ")"
        );

        return toDto(actualizado, categoria, area);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "estadisticasActivos", allEntries = true),
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "areas", allEntries = true)
    })
    public void eliminarActivo(Long id) {
        Activo activo = activoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Recurso no encontrado con ID: " + id));

        if (solicitudRepository.existsByActivoId(id)) {
            throw new BusinessRuleException(
                "No se puede eliminar el recurso '" + activo.getCodigoPatrimonial()
                    + "' porque tiene historial de solicitudes de préstamo asociadas."
            );
        }

        activoRepository.deleteById(id);

        auditoriaService.registrarDesdeContexto(
            "ELIMINAR_RECURSO",
            "/api/activos/" + id,
            "Recurso eliminado: " + activo.getCodigoPatrimonial() + " - " + activo.getEquipo()
        );
    }

    /**
     * Métricas agregadas e indicadores de impacto social protegidos por caché Redis.
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "estadisticasActivos", key = "'resumen'")
    public EstadisticasDTO obtenerEstadisticas() {
        long total = activoRepository.count();
        long disponibles = activoRepository.countByEstado("Disponible");
        long enPrestamo = activoRepository.countByEstado("En Préstamo");
        long enReacondicionamiento = activoRepository.countByEstado("En Reacondicionamiento");
        long deBaja = activoRepository.countByEstado("De Baja");

        return new EstadisticasDTO(
            total,
            disponibles,
            enPrestamo,
            enReacondicionamiento,
            deBaja,
            categoriaRepository.count(),
            areaRepository.count(),
            solicitudRepository.countByEstado("Pendiente"),
            solicitudRepository.countByEstado("Aprobada"),
            solicitudRepository.countByEstado("Devuelta"),
            usuarioRepository.countByRolAndActivoTrue("ROLE_BENEFICIARIO"),
            activoRepository.sumarInversionTotal(),
            activoRepository.resumenPorCategoria(),
            activoRepository.resumenPorArea()
        );
    }

    private void aplicarCampos(Activo activo, ActivoRequest req, String codigo, Categoria categoria, Area area) {
        activo.setCodigoPatrimonial(codigo);
        activo.setEquipo(req.equipo().trim());
        activo.setMarca(req.marca().trim());
        activo.setNumeroSerie(req.numeroSerie() != null ? req.numeroSerie().trim() : null);
        activo.setEstado(req.estado().trim());
        activo.setCostoUsd(req.costoUsd());
        activo.setFechaAdquisicion(req.fechaAdquisicion() != null ? req.fechaAdquisicion() : LocalDate.now());
        activo.setCategoria(categoria);
        activo.setArea(area);
        activo.setObservaciones(req.observaciones() != null ? req.observaciones().trim() : null);
    }

    private ActivoDTO toDto(Activo a, Categoria c, Area ar) {
        boolean enRevision = a.getId() != null
            && solicitudRepository.existsByActivoIdAndEstadoIn(a.getId(), List.of("Pendiente"));
        return new ActivoDTO(
            a.getId(),
            a.getCodigoPatrimonial(),
            a.getEquipo(),
            a.getMarca(),
            a.getNumeroSerie(),
            a.getEstado(),
            a.getCostoUsd(),
            a.getFechaAdquisicion(),
            c.getId(),
            c.getNombre(),
            ar.getId(),
            ar.getNombre(),
            a.getObservaciones(),
            enRevision
        );
    }

    private String validarCampoOrden(String sortBy) {
        if (sortBy == null) return "id";
        return switch (sortBy) {
            case "id", "codigoPatrimonial", "equipo", "marca", "estado", "costoUsd", "fechaAdquisicion" -> sortBy;
            default -> "id";
        };
    }
}
