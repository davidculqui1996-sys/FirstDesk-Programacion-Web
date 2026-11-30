package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public record CategoriaDTO(
    Long id,
    String nombre,
    String descripcion,
    Boolean activo,
    LocalDateTime creadoEn,
    long totalActivos
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
