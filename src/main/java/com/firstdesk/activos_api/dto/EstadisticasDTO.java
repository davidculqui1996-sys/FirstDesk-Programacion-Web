package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

public record EstadisticasDTO(
    long totalActivos,
    long operativos,
    long enMantenimiento,
    long deBaja,
    long totalCategorias,
    long totalAreas,
    BigDecimal inversionTotalUsd,
    List<ResumenGrupoDTO> porCategoria,
    List<ResumenGrupoDTO> porArea
) implements Serializable {
    private static final long serialVersionUID = 1L;

    public record ResumenGrupoDTO(
        String nombre,
        long cantidad,
        BigDecimal inversionUsd
    ) implements Serializable {
        private static final long serialVersionUID = 1L;
    }
}
