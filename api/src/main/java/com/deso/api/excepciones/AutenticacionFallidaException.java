package com.deso.api.excepciones;

/**
 * Excepción lanzada cuando las credenciales de un consultor o candidato son inválidas (HTTP 401).
 */
public class AutenticacionFallidaException extends RuntimeException {

    public AutenticacionFallidaException(String mensaje) {
        super(mensaje);
    }
}
