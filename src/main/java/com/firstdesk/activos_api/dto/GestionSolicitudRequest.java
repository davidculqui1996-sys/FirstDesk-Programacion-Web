package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Solicitud de cambio de estado sobre un préstamo solidario (solo ROLE_ADMIN y ROLE_VOLUNTARIO).
 */
public record GestionSolicitudRequest(
    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
        regexp = "Aprobada|Devuelta|Rechazada",
        message = "Estado inválido. Use: Aprobada, Devuelta o Rechazada"
    )
    String estado,

    @Size(max = 300, message = "La observación no debe exceder 300 caracteres")
    String observacionGestion
) {}
