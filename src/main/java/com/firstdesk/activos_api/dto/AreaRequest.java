package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AreaRequest(
    @NotBlank(message = "El nombre del área es obligatorio")
    @Size(max = 80, message = "El nombre no debe exceder 80 caracteres")
    String nombre,

    @NotBlank(message = "La ubicación es obligatoria")
    @Size(max = 120, message = "La ubicación no debe exceder 120 caracteres")
    String ubicacion,

    @NotBlank(message = "El responsable es obligatorio")
    @Size(max = 100, message = "El responsable no debe exceder 100 caracteres")
    String responsable
) {}
