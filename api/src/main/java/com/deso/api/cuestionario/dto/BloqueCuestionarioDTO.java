package com.deso.api.cuestionario.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representación de un bloque de preguntas activo para su resolución en pantalla (CU26).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BloqueCuestionarioDTO {

    private Integer idCuestionario;
    private int numeroBloque;
    private int totalBloques;
    private boolean esUltimoBloque;
    private Long segundosRestantes;

    @Builder.Default
    private List<PreguntaCuestionarioDTO> preguntas = new ArrayList<>();
}
