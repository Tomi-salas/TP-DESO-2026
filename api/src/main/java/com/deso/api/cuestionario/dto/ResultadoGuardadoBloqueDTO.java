package com.deso.api.cuestionario.dto;

import com.deso.api.cuestionario.EstadoCuestionario;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resultado del intento de guardado de un bloque en CU26.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoGuardadoBloqueDTO {

    private boolean preguntasSinResponder;
    private boolean cuestionarioFinalizado;
    private boolean tiempoExpirado;
    private EstadoCuestionario estadoFinal;
    private String mensaje;
    private BloqueCuestionarioDTO siguienteBloque;
}
