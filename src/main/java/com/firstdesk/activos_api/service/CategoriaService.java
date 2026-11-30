package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.dto.CategoriaDTO;
import com.firstdesk.activos_api.dto.CategoriaRequest;
import com.firstdesk.activos_api.exception.BusinessRuleException;
import com.firstdesk.activos_api.exception.ResourceNotFoundException;
import com.firstdesk.activos_api.model.Categoria;
import com.firstdesk.activos_api.repository.ActivoRepository;
import com.firstdesk.activos_api.repository.CategoriaRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ActivoRepository activoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ActivoRepository activoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.activoRepository = activoRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "categorias", key = "'all'")
    public List<CategoriaDTO> listarTodas() {
        return categoriaRepository.listarConConteoActivos();
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtenerPorId(Long id) {
        Categoria c = categoriaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + id));
        long conteo = activoRepository.countByCategoriaId(id);
        return new CategoriaDTO(c.getId(), c.getNombre(), c.getDescripcion(), c.getActivo(), c.getCreadoEn(), conteo);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public CategoriaDTO crear(CategoriaRequest request) {
        String nombre = request.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new BusinessRuleException("Ya existe una categoría con el nombre: " + nombre);
        }
        Categoria entity = new Categoria(
            nombre,
            request.descripcion() != null ? request.descripcion().trim() : null,
            request.activo() != null ? request.activo() : Boolean.TRUE
        );
        Categoria saved = categoriaRepository.save(entity);
        return new CategoriaDTO(saved.getId(), saved.getNombre(), saved.getDescripcion(), saved.getActivo(), saved.getCreadoEn(), 0L);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public CategoriaDTO actualizar(Long id, CategoriaRequest request) {
        Categoria entity = categoriaRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + id));
        String nombre = request.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new BusinessRuleException("Ya existe otra categoría con el nombre: " + nombre);
        }
        entity.setNombre(nombre);
        entity.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);
        if (request.activo() != null) {
            entity.setActivo(request.activo());
        }
        Categoria saved = categoriaRepository.save(entity);
        long conteo = activoRepository.countByCategoriaId(id);
        return new CategoriaDTO(saved.getId(), saved.getNombre(), saved.getDescripcion(), saved.getActivo(), saved.getCreadoEn(), conteo);
    }

    @Transactional
    @Caching(evict = {
        @CacheEvict(value = "categorias", allEntries = true),
        @CacheEvict(value = "estadisticasActivos", allEntries = true)
    })
    public void eliminar(Long id) {
        if (!categoriaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Categoría no encontrada con ID: " + id);
        }
        long asociados = activoRepository.countByCategoriaId(id);
        if (asociados > 0) {
            throw new BusinessRuleException(
                "No se puede eliminar la categoría porque tiene " + asociados + " activo(s) asociado(s)."
            );
        }
        categoriaRepository.deleteById(id);
    }
}
