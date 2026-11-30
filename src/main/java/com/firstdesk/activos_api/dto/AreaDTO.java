package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public record AreaDTO(
    Long id,
    String nombre,
    String ubicacion,
    String responsable,
    LocalDateTime creadoEn,
    long totalActivos
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
