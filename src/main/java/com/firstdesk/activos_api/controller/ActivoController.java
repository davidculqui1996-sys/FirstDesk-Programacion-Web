package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.model.Activo;
import com.firstdesk.activos_api.service.ActivoService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/activos")
public class ActivoController {
    
    private final ActivoService activoService;

    public ActivoController(ActivoService activoService) {
        this.activoService = activoService;
    }

    @PostMapping
    public Activo registrarActivo(@RequestBody Activo activo) {
        return activoService.crearActivo(activo);
    }

    @GetMapping
    public List<Activo> obtenerTodos() {
        return activoService.listarActivos();
    }

    @DeleteMapping("/{id}")
    public void eliminarActivo(@PathVariable Long id) {
        activoService.eliminarActivo(id);
    }
}