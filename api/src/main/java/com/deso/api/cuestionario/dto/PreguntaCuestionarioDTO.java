package com.deso.api.cuestionario.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Pregunta sorteada dentro de un bloque de cuestionario junto con sus opciones ordenadas (CU26).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreguntaCuestionarioDTO {

    private Integer idBloquePregunta;
    private Integer orden;
    private String texto;
    private String descripcion;

    @Builder.Default
    private List<OpcionCuestionarioDTO> opciones = new ArrayList<>();
}
