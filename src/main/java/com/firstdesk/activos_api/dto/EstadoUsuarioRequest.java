package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Solicitud de administrador para aprobar/habilitar o desactivar una cuenta de usuario.
 */
public record EstadoUsuarioRequest(
    @NotNull(message = "Debe indicar si la cuenta quedará activa o inactiva")
    Boolean activo
) {}
