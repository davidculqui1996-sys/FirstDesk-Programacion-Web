package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.AreaDTO;
import com.firstdesk.activos_api.dto.AreaRequest;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Area;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.AreaRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AreaService {

    private final AreaRepository areaRepository;
    private final ActivoRepository activoRepository;

    public AreaService(AreaRepository areaRepository, ActivoRepository activoRepository) {
        this.areaRepository = areaRepository;
        this.activoRepository = activoRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "areas", key = "'all'")
    public List<AreaDTO> listarTodas() {
        return areaRepository.listarConConteoActivos();
    }

    @Transactional(readOnly = true)
    public AreaDTO obtenerPorId(Long id) {
        Area ar = areaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Área no encontrada con ID: " + id));
        long conteo = activoRepository.countByAreaId(id);
        return new AreaDTO(ar.getId(), ar.getNombre(), ar.getUbicacion(), ar.getResponsable(), ar.getCreadoEn(), conteo);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "areas", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public AreaDTO crear(AreaRequest request) {
        String nombre = request.nombre().trim();
        if (areaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessRuleException("Ya existe un área con el nombre: " + nombre);
        }
        Area entity = new Area(nombre, request.ubicacion().trim(), request.responsable().trim());
        Area saved = areaRepository.save(entity);
        return new AreaDTO(saved.getId(), saved.getNombre(), saved.getUbicacion(), saved.getResponsable(), saved.getCreadoEn(), 0L);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "areas", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public AreaDTO actualizar(Long id, AreaRequest request) {
        Area entity = areaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Área no encontrada con ID: " + id));
        String nombre = request.nombre().trim();
        if (areaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new BusinessRuleException("Ya existe otra área con el nombre: " + nombre);
        }
        entity.setNombre(nombre);
        entity.setUbicacion(request.ubicacion().trim());
        entity.setResponsable(request.responsable().trim());
        Area saved = areaRepository.save(entity);
        long conteo = activoRepository.countByAreaId(id);
        return new AreaDTO(saved.getId(), saved.getNombre(), saved.getUbicacion(), saved.getResponsable(), saved.getCreadoEn(), conteo);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "areas", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public void eliminar(Long id) {
        if (!areaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Área no encontrada con ID: " + id);
        }
        long asociados = activoRepository.countByAreaId(id);
        if (asociados > 0) {
            throw new BusinessRuleException(
                "No se puede eliminar el área porque tiene " + asociados + " activo(s) asignado(s)."
            );
        }
        areaRepository.deleteById(id);
    }
}
