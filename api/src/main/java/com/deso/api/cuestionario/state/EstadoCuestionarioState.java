package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import java.time.LocalDateTime;

/**
 * Interfaz del Patrón State que encapsula las transiciones y validaciones del ciclo de vida
 * de un {@link Cuestionario} (ACTIVO, EN_PROCESO, COMPLETO, INCOMPLETO, SIN_CONTESTAR).
 */
public interface EstadoCuestionarioState {

    EstadoCuestionario getTipoEstado();

    void registrarIngreso(Cuestionario cuestionario, LocalDateTime ahora);

    void iniciar(Cuestionario cuestionario, LocalDateTime ahora);

    void completar(Cuestionario cuestionario, LocalDateTime ahora);

    void marcarIncompleto(Cuestionario cuestionario, LocalDateTime ahora);

    void marcarSinContestar(Cuestionario cuestionario, LocalDateTime ahora);
}
