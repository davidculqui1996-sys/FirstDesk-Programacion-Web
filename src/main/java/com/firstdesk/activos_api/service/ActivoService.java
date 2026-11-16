package com.firstdesk.activos_api.service;

import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.repository.ActivoRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivoService {
    
    private final ActivoRepository activoRepository;

    public ActivoService(ActivoRepository activoRepository) {
        this.activoRepository = activoRepository;
    }

    public Activo crearActivo(Activo activo) {
        if (activo.getEquipo() == null || activo.getEquipo().trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del equipo es obligatorio");
        }
        return activoRepository.guardar(activo);
    }

    public List<Activo> listarActivos() {
        return activoRepository.obtenerTodos();
    }

    public void eliminarActivo(Long id) {
        activoRepository.eliminar(id);
    }
}