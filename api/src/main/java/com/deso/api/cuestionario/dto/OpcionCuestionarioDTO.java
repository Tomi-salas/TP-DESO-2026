package com.deso.api.cuestionario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Opción de respuesta visible por el candidato al contestar una pregunta (sin exponer su ponderación).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionCuestionarioDTO {

    private Integer idOpcion;
    private Integer ordenVisualizacion;
    private String descripcion;
}
