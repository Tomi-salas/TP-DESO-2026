package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.excepciones.ReglaNegocioException;
import java.time.LocalDateTime;
import org.springframework.stereotype.Component;

/**
 * Estado concreto EN_PROCESO: cuestionario ya iniciado con bloques asignados y reloj en marcha.
 */
@Component
public class EstadoEnProcesoState implements EstadoCuestionarioState {

    @Override
    public EstadoCuestionario getTipoEstado() {
        return EstadoCuestionario.EN_PROCESO;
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
        // Reingreso válido: ya está EN_PROCESO y conserva su fechaHoraInicio original.
    }

    @Override
    public void completar(Cuestionario cuestionario, LocalDateTime ahora) {
        cuestionario.setEstado(EstadoCuestionario.COMPLETO);
        cuestionario.setFechaFinalizacion(ahora.toLocalDate());
        cuestionario.setHoraFinalizacion(ahora.toLocalTime());
        cuestionario.setFechaHoraCambioEstado(ahora);
    }

    @Override
    public void marcarIncompleto(Cuestionario cuestionario, LocalDateTime ahora) {
        cuestionario.setEstado(EstadoCuestionario.INCOMPLETO);
        cuestionario.setFechaHoraCambioEstado(ahora);
    }

    @Override
    public void marcarSinContestar(Cuestionario cuestionario, LocalDateTime ahora) {
        throw new ReglaNegocioException(
                "Un cuestionario EN_PROCESO no puede pasar al estado SIN_CONTESTAR");
    }
}
