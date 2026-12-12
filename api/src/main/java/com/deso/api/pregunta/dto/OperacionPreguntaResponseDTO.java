package com.deso.api.pregunta.dto;

import com.deso.api.pregunta.ResultadoAltaPregunta;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OperacionPreguntaResponseDTO {

    private ResultadoAltaPregunta resultado;
    private String mensaje;
    private PreguntaDTO pregunta;
}