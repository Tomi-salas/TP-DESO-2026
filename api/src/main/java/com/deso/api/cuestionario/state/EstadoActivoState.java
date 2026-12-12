package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.excepciones.ReglaNegocioException;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * Estado concreto ACTIVO: cuestionario recién generado y pendiente de ser iniciado por el candidato.
 */
@Component
public class EstadoActivoState implements EstadoCuestionarioState {

    @Override
    public EstadoCuestionario getTipoEstado() {
        return EstadoCuestionario.ACTIVO;
    }

    @Override
    public void registrarIngreso(Cuestionario cuestionario, LocalDateTime ahora) {
        int accesosActuales = cuestionario.getCantidadAccesos() != null
                ? cuestionario.getCantidadAccesos()
                : 0;
        cuestionario.setCantidadAccesos(accesosActuales + 1);
        cuestionario.setFechaHoraUltimoIngreso(ahora);
    }

    @Override
    public void iniciar(Cuestionario cuestionario, LocalDateTime ahora) {
        cuestionario.setEstado(EstadoCuestionario.EN_PROCESO);
        cuestionario.setFechaHoraInicio(ahora);
        cuestionario.setFechaHoraCambioEstado(ahora);
    }

    @Override
    public void completar(Cuestionario cuestionario, LocalDateTime ahora) {
        throw new ReglaNegocioException(
                "No se puede finalizar como COMPLETO un cuestionario en estado ACTIVO sin haberlo iniciado");
    }

    @Override
    public void marcarIncompleto(Cuestionario cuestionario, LocalDateTime ahora) {
        cuestionario.setEstado(EstadoCuestionario.INCOMPLETO);
        cuestionario.setFechaHoraCambioEstado(ahora);
    }

    @Override
    public void marcarSinContestar(Cuestionario cuestionario, LocalDateTime ahora) {
        cuestionario.setEstado(EstadoCuestionario.SIN_CONTESTAR);
        cuestionario.setFechaHoraCambioEstado(ahora);
    }
}
