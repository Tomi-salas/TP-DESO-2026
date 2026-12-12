package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.excepciones.ReglaNegocioException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Fábrica que resuelve polimórficamente el objeto {@link EstadoCuestionarioState}
 * correspondiente al estado actual de un {@link Cuestionario}.
 */
@Component
public class EstadoCuestionarioStateFactory {

    private final Map<EstadoCuestionario, EstadoCuestionarioState> estados =
            new EnumMap<>(EstadoCuestionario.class);

    public EstadoCuestionarioStateFactory(List<EstadoCuestionarioState> implementaciones) {
        if (implementaciones != null) {
            for (EstadoCuestionarioState state : implementaciones) {
                estados.put(state.getTipoEstado(), state);
            }
        }
    }

    public EstadoCuestionarioState obtenerState(Cuestionario cuestionario) {
        if (cuestionario == null || cuestionario.getEstado() == null) {
            throw new ReglaNegocioException("El cuestionario no posee un estado válido");
        }
        EstadoCuestionarioState state = estados.get(cuestionario.getEstado());
        if (state == null) {
            throw new ReglaNegocioException(
                    "No hay implementación State registrada para el estado " + cuestionario.getEstado());
        }
        return state;
    }
}
