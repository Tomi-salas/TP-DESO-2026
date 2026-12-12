package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.excepciones.ReglaNegocioException;
import java.time.LocalDateTime;

/**
 * Clase base abstracta para los estados terminales del cuestionario (COMPLETO, INCOMPLETO, SIN_CONTESTAR).
 */
public abstract class EstadoTerminalBaseState implements EstadoCuestionarioState {

    private ReglaNegocioException rechazarTransicion(String operacion) {
        return new ReglaNegocioException(
                "Operación '" + operacion + "' no permitida: el cuestionario ya se encuentra en estado final "
                        + getTipoEstado());
    }

    @Override
    public void registrarIngreso(Cuestionario cuestionario, LocalDateTime ahora) {
        throw rechazarTransicion("registrarIngreso");
    }

    @Override
    public void iniciar(Cuestionario cuestionario, LocalDateTime ahora) {
        throw rechazarTransicion("iniciar");
    }

    @Override
    public void completar(Cuestionario cuestionario, LocalDateTime ahora) {
        throw rechazarTransicion("completar");
    }

    @Override
    public void marcarIncompleto(Cuestionario cuestionario, LocalDateTime ahora) {
        throw rechazarTransicion("marcarIncompleto");
    }

    @Override
    public void marcarSinContestar(Cuestionario cuestionario, LocalDateTime ahora) {
        throw rechazarTransicion("marcarSinContestar");
    }
}
