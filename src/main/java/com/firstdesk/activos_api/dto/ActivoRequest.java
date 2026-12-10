package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Solicitud validada para registrar o actualizar un recurso educativo o equipo TI solidario.
 */
public record ActivoRequest(
    @NotBlank(message = "El código de inventario es obligatorio")
    @Size(max = 30, message = "El código no debe exceder 30 caracteres")
    String codigoPatrimonial,

    @NotBlank(message = "El nombre del recurso o equipo es obligatorio")
    @Size(max = 150, message = "El nombre del equipo no debe exceder 150 caracteres")
    String equipo,

    @NotBlank(message = "La marca o editorial es obligatoria")
    @Size(max = 80, message = "La marca no debe exceder 80 caracteres")
    String marca,

    @Size(max = 80, message = "El número de serie no debe exceder 80 caracteres")
    String numeroSerie,

    @NotBlank(message = "El estado es obligatorio")
    @Pattern(
        regexp = "Disponible|En Préstamo|En Reacondicionamiento|De Baja",
        message = "Estado inválido. Use: Disponible, En Préstamo, En Reacondicionamiento o De Baja"
    )
    String estado,

    @NotNull(message = "El valor referencial en USD es obligatorio")
    @DecimalMin(value = "0.00", message = "El valor referencial no puede ser negativo")
    BigDecimal costoUsd,

    LocalDate fechaAdquisicion,

    @NotNull(message = "La categoría es obligatoria")
    Long categoriaId,

    @NotNull(message = "La sede beneficiaria es obligatoria")
    Long areaId,

    @Size(max = 300, message = "Las observaciones no deben exceder 300 caracteres")
    String observaciones
) {}
