package com.firstdesk.activos_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Proyección DTO de una solicitud de préstamo solidario para la interfaz web y API REST.
 */
public record SolicitudDTO(
    Long id,
    Long activoId,
    String codigoPatrimonial,
    String equipo,
    String sedeNombre,
    Long usuarioId,
    String username,
    String solicitanteNombre,
    String institucionEducativa,
    String distrito,
    String motivo,
    String estado,
    LocalDate fechaSolicitud,
    LocalDate fechaDevolucionEstimada,
    String observacionGestion,
    LocalDateTime creadoEn
) {}
