package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.EstadoCuestionario;
import org.springframework.stereotype.Component;

/**
 * Estado terminal COMPLETO.
 */
@Component
public class EstadoCompletoState extends EstadoTerminalBaseState {

    @Override
    public EstadoCuestionario getTipoEstado() {
        return EstadoCuestionario.COMPLETO;
    }
}
