package com.firstdesk.activos_api.dto;

import jakarta.validation.constraints.*;

/**
 * Solicitud de auto-registro seguro para nuevos estudiantes o docentes beneficiarios en Huancayo.
 * El rol ROLE_BENEFICIARIO se asigna exclusivamente en el servidor para evitar escalación de privilegios.
 */
public record RegistroUsuarioRequest(
    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(min = 4, max = 50, message = "El usuario debe tener entre 4 y 50 caracteres")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "El usuario solo puede contener letras, números, puntos, guiones y guion bajo")
    String username,

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
    @Pattern(
        regexp = "^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d).+$",
        message = "La contraseña debe incluir al menos una mayúscula, una minúscula y un número"
    )
    String password,

    @NotBlank(message = "El nombre completo es obligatorio")
    @Size(min = 4, max = 120, message = "El nombre completo debe tener entre 4 y 120 caracteres")
    String nombreCompleto,

    @NotBlank(message = "El correo electrónico es obligatorio")
    @Email(message = "Ingrese un correo electrónico válido")
    @Size(max = 120, message = "El correo no debe exceder 120 caracteres")
    String email,

    @NotBlank(message = "El distrito de Huancayo es obligatorio")
    @Size(max = 80, message = "El distrito no debe exceder 80 caracteres")
    String distrito
) {}
