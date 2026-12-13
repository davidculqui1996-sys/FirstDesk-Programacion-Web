package com.firstdesk.activos_api.dto;

import java.time.LocalDateTime;

/**
 * Perfil público del usuario (nunca incluye passwordHash).
 */
public record UsuarioInfoDTO(
    Long id,
    String username,
    String nombreCompleto,
    String email,
    String distrito,
    String rol,
    String rolEtiqueta,
    Boolean activo,
    LocalDateTime creadoEn
) {}
