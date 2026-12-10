package com.firstdesk.activos_api.dto;

/**
 * Perfil público del usuario autenticado (nunca incluye passwordHash).
 */
public record UsuarioInfoDTO(
    Long id,
    String username,
    String nombreCompleto,
    String email,
    String distrito,
    String rol,
    String rolEtiqueta
) {}
