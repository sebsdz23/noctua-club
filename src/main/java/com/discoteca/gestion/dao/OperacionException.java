package com.discoteca.gestion.dao;

/**
 * Error de negocio detectado dentro de una operacion transaccional.
 * El controlador la captura y la muestra como aviso al usuario.
 * Al ser RuntimeException, provoca el rollback de la transaccion.
 */
public class OperacionException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OperacionException(String mensaje) {
        super(mensaje);
    }
}
