package com.firstdesk.activos_api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Sugerencias reutilizables para autocompletar formularios del catálogo solidario.
 */
public record SugerenciasCatalogoDTO(
    String siguienteCodigo,
    List<String> marcas,
    List<PlantillaEquipoDTO> equiposSimilares
) {
    public record PlantillaEquipoDTO(
        String equipo,
        String marca,
        Long categoriaId,
        Long areaId,
        BigDecimal costoUsd,
        String observaciones
    ) {}
}
