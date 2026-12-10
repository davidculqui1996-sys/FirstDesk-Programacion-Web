package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Solicitud de cambio de estado sobre un préstamo solidario.
 * Exige una observación o concepto de gestión para mantener trazabilidad en cada entrega, devolución o rechazo.
 */
public record GestionSolicitudRequest(
    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
        regexp = "Aprobada|Devuelta|Rechazada",
        message = "Estado inválido. Use: Aprobada, Devuelta o Rechazada"
    )
    String estado,

    @NotBlank(message = "Debe ingresar un concepto u observación de gestión")
    @Size(min = 5, max = 300, message = "La observación debe tener entre 5 y 300 caracteres")
    String observacionGestion
) {}
