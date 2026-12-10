package com.firstdesk.activos_api.dto;

import java.time.LocalDateTime;

/**
 * DTO de solo lectura para consultar eventos de la bitácora de auditoría de seguridad.
 */
public record AuditoriaDTO(
    Long id,
    String usuario,
    String rol,
    String evento,
    String recurso,
    String detalle,
    String ipOrigen,
    LocalDateTime fechaHora
) {}
