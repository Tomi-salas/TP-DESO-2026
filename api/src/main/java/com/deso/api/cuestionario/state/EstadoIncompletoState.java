package com.deso.api.cuestionario.state;

import com.deso.api.cuestionario.EstadoCuestionario;
import org.springframework.stereotype.Component;

/**
 * Estado terminal INCOMPLETO.
 */
@Component
public class EstadoIncompletoState extends EstadoTerminalBaseState {

    @Override
    public EstadoCuestionario getTipoEstado() {
        return EstadoCuestionario.INCOMPLETO;
    }
}
