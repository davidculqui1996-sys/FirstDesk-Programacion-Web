package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.ActivoDTO;
import com.firstdesk.activos_api.dto.ActivoRequest;
import com.firstdesk.activos_api.dto.EstadisticasDTO;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.model.Area;
import com.firstdesk.activos_api.model.Categoria;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import com.firstdesk.activos_api.repository.CategoriaRepository;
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

@Service
public class ActivoService {

    private final ActivoRepository activoRepository;
    private final CategoriaRepository categoriaRepository;
    private final AreaRepository areaRepository;

    public ActivoService(
        ActivoRepository activoRepository,
        CategoriaRepository categoriaRepository,
        AreaRepository areaRepository
    ) {
        this.activoRepository = activoRepository;
        this.categoriaRepository = categoriaRepository;
        this.areaRepository = areaRepository;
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
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 5), 100);
        String campoOrden = validarCampoOrden(sortBy);
        Sort sort = "asc".equalsIgnoreCase(direction)
            ? Sort.by(campoOrden).ascending()
            : Sort.by(campoOrden).descending();
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        String estadoFiltro = (estado != null && !estado.isBlank()) ? estado.trim() : null;
        String patron = (q != null && !q.isBlank()) ? q.trim().toLowerCase() + "%" : null;

        return activoRepository.buscarOptimizado(estadoFiltro, categoriaId, areaId, patron, pageable);
    }

    @Transactional(readOnly = true)
    public ActivoDTO obtenerPorId(Long id) {
        return activoRepository.findDtoById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Activo no encontrado con ID: " + id));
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
            throw new BusinessRuleException("Ya existe un activo con el código patrimonial: " + codigo);
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + request.categoriaId()));
        Area area = areaRepository.findById(request.areaId())
            .orElseThrow(() -> new ResourceNotFoundException("Área no encontrada con ID: " + request.areaId()));

        Activo activo = new Activo();
        aplicarCampos(activo, request, codigo, categoria, area);
        Activo guardado = activoRepository.save(activo);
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
            .orElseThrow(() -> new ResourceNotFoundException("Activo no encontrado con ID: " + id));

        String codigo = request.codigoPatrimonial().trim().toUpperCase();
        if (activoRepository.existsByCodigoPatrimonialIgnoreCaseAndIdNot(codigo, id)) {
            throw new BusinessRuleException("Ya existe otro activo con el código patrimonial: " + codigo);
        }

        Categoria categoria = categoriaRepository.findById(request.categoriaId())
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + request.categoriaId()));
        Area area = areaRepository.findById(request.areaId())
            .orElseThrow(() -> new ResourceNotFoundException("Área no encontrada con ID: " + request.areaId()));

        aplicarCampos(activo, request, codigo, categoria, area);
        Activo actualizado = activoRepository.save(activo);
        return toDto(actualizado, categoria, area);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "estadisticasActivos", allEntries = true),
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "areas", allEntries = true)
    })
    public void eliminarActivo(Long id) {
        if (!activoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Activo no encontrado con ID: " + id);
        }
        activoRepository.deleteById(id);
    }

    /**
     * Estadísticas agregadas protegidas por caché NoSQL (Redis en Docker / SimpleCache en perfil local).
     * Reduce 6 consultas SQL agregadas a 0 consultas en llamadas repetitivas.
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "estadisticasActivos", key = "'resumen'")
    public EstadisticasDTO obtenerEstadisticas() {
        long total = activoRepository.count();
        long operativos = activoRepository.countByEstado("Operativo");
        long mantenimiento = activoRepository.countByEstado("En Mantenimiento");
        long baja = activoRepository.countByEstado("De Baja");
        return new EstadisticasDTO(
            total,
            operativos,
            mantenimiento,
            baja,
            categoriaRepository.count(),
            areaRepository.count(),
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
            a.getObservaciones()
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
