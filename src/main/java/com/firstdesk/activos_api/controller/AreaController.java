package com.firstdesk.activos_api.controller;

import com.firstdesk.activos_api.dto.AreaDTO;
import com.firstdesk.activos_api.dto.AreaRequest;
import com.firstdesk.activos_api.service.AreaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST para sedes educativas y centros de acopio solidarios en Huancayo, Junín.
 * Lectura disponible para usuarios autenticados; escritura restringida a ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/areas")
public class AreaController {

    private final AreaService areaService;

    public AreaController(AreaService areaService) {
        this.areaService = areaService;
    }

    @GetMapping
    public List<AreaDTO> listar() {
        return areaService.listarTodas();
    }

    @GetMapping("/{id}")
    public AreaDTO obtener(@PathVariable Long id) {
        return areaService.obtenerPorId(id);
    }

    @PostMapping
    public ResponseEntity<AreaDTO> crear(@Valid @RequestBody AreaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(areaService.crear(request));
    }

    @PutMapping("/{id}")
    public AreaDTO actualizar(@PathVariable Long id, @Valid @RequestBody AreaRequest request) {
        return areaService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        areaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
