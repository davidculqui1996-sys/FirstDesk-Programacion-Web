package com.firstdesk.activos_api.exception;

/**
 * Excepción de negocio lanzada cuando un usuario autenticado intenta acceder o modificar
 * un recurso que no le pertenece (control anti-IDOR) o carece de permisos suficientes.
 */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
