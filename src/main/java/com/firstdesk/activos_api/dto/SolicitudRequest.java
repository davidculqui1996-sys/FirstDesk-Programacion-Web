package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

/**
 * Solicitud validada para pedir el préstamo solidario de un recurso educativo o equipo TI.
 */
public record SolicitudRequest(
    @NotNull(message = "Debe seleccionar un recurso disponible")
    Long activoId,

    @NotBlank(message = "La institución educativa es obligatoria")
    @Size(max = 120, message = "La institución educativa no debe exceder 120 caracteres")
    String institucionEducativa,

    @NotBlank(message = "El distrito es obligatorio")
    @Size(max = 80, message = "El distrito no debe exceder 80 caracteres")
    String distrito,

    @NotBlank(message = "Debe describir brevemente el motivo educativo de la solicitud")
    @Size(min = 10, max = 300, message = "El motivo debe tener entre 10 y 300 caracteres")
    String motivo,

    @NotNull(message = "La fecha estimada de devolución es obligatoria")
    @FutureOrPresent(message = "La fecha de devolución debe ser igual o posterior a hoy")
    LocalDate fechaDevolucionEstimada
) {}
