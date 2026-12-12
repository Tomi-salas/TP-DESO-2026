package com.deso.api.excepciones;

/**
 * Excepción lanzada ante conflictos de estado o duplicidad de negocio (HTTP 409).
 */
public class ConflictoNegocioException extends ReglaNegocioException {

    public ConflictoNegocioException(String mensaje) {
        super(mensaje);
    }
}
