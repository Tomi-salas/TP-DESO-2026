package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.EstadoCuestionario;
import org.springframework.stereotype.Component;

/**
 * Estado terminal SIN_CONTESTAR.
 */
@Component
public class EstadoSinContestarState extends EstadoTerminalBaseState {

    @Override
    public EstadoCuestionario getTipoEstado() {
        return EstadoCuestionario.SIN_CONTESTAR;
    }
}
