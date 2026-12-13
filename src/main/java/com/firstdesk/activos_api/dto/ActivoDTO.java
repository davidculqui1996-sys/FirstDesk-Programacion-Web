package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ActivoDTO(
    Long id,
    String codigoPatrimonial,
    String equipo,
    String marca,
    String numeroSerie,
    String estado,
    BigDecimal costoUsd,
    LocalDate fechaAdquisicion,
    Long categoriaId,
    String categoriaNombre,
    Long areaId,
    String areaNombre,
    String observaciones,
    boolean enRevision
) implements Serializable {
    private static final long serialVersionUID = 2L;
}
