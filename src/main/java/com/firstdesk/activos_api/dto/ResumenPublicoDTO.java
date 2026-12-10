package com.firstdesk.activos_api.dto;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Resumen público agregado de impacto social para la pantalla de acceso (sin datos personales).
 */
public record ResumenPublicoDTO(
    long totalRecursos,
    long disponibles,
    long sedesHuancayo,
    long prestamosGestionados,
    BigDecimal ahorroSocialUsd
) implements Serializable {
    private static final long serialVersionUID = 1L;
}
