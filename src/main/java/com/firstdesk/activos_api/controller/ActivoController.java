package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.ActivoDTO;
import com.firstdesk.activos_api.dto.ActivoRequest;
import com.firstdesk.activos_api.dto.EstadisticasDTO;
import com.firstdesk.activos_api.dto.SugerenciasCatalogoDTO;
import com.firstdesk.activos_api.service.ActivoService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controlador REST para el catálogo solidario de equipos TI y recursos educativos.
 * Protegido mediante políticas RBAC en SecurityConfig y política de mismo origen (sin CORS wildcard '*').
 */
@RestController
@RequestMapping("/api/activos")
public class ActivoController {

    private final ActivoService activoService;

    public ActivoController(ActivoService activoService) {
        this.activoService = activoService;
    }

    @GetMapping
    public Page<ActivoDTO> listarPaginado(
        @RequestParam(required = false) String estado,
        @RequestParam(required = false) Long categoriaId,
        @RequestParam(required = false) Long areaId,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "false") boolean soloLibres,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "15") int size,
        @RequestParam(defaultValue = "id") String sortBy,
        @RequestParam(defaultValue = "asc") String direction
    ) {
        return activoService.buscarActivos(estado, categoriaId, areaId, q, soloLibres, page, size, sortBy, direction);
    }

    @GetMapping("/{id}")
    public ActivoDTO obtenerPorId(@PathVariable Long id) {
        return activoService.obtenerPorId(id);
    }

    @GetMapping("/estadisticas")
    public EstadisticasDTO obtenerEstadisticas() {
        return activoService.obtenerEstadisticas();
    }

    @GetMapping("/sugerencias")
    public SugerenciasCatalogoDTO obtenerSugerencias() {
        return activoService.obtenerSugerenciasCatalogo();
    }

    @PostMapping
    public ResponseEntity<ActivoDTO> registrarActivo(@Valid @RequestBody ActivoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(activoService.crearActivo(request));
    }

    @PutMapping("/{id}")
    public ActivoDTO actualizarActivo(@PathVariable Long id, @Valid @RequestBody ActivoRequest request) {
        return activoService.actualizarActivo(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarActivo(@PathVariable Long id) {
        activoService.eliminarActivo(id);
        return ResponseEntity.noContent().build();
    }
}
