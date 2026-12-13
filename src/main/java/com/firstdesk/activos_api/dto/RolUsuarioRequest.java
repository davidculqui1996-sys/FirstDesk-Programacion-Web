package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Solicitud de administrador para actualizar el rol asignado a un usuario existente.
 */
public record RolUsuarioRequest(
    @NotBlank(message = "El rol es obligatorio")
    @Pattern(
        regexp = "ROLE_ADMIN|ROLE_VOLUNTARIO|ROLE_BENEFICIARIO",
        message = "Rol inválido. Use: ROLE_ADMIN, ROLE_VOLUNTARIO o ROLE_BENEFICIARIO"
    )
    String rol
) {}
