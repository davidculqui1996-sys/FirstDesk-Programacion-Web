package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * Métricas operativas y de impacto social de FirstDesk Social - Huancayo (almacenadas en caché Redis).
 */
public record EstadisticasDTO(
    long totalActivos,
    long disponibles,
    long enPrestamo,
    long enReacondicionamiento,
    long deBaja,
    long totalCategorias,
    long totalAreas,
    long solicitudesPendientes,
    long solicitudesAprobadas,
    long prestamosDevueltos,
    long beneficiariosRegistrados,
    BigDecimal ahorroSocialUsd,
    List<ResumenGrupoDTO> porCategoria,
    List<ResumenGrupoDTO> porArea
) implements Serializable {
    private static final long serialVersionUID = 2L;

    public record ResumenGrupoDTO(
        String nombre,
        long cantidad,
        BigDecimal inversionUsd
    ) implements Serializable {
        private static final long serialVersionUID = 1L;
    }
}
