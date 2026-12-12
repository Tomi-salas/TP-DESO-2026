package com.deso.api.evaluacion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Competencia requerida por un puesto junto con su puntaje mínimo para mostrar en CU25.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PuestoCompetenciaResumenDTO {

    private Integer codigoCompetencia;
    private String nombreCompetencia;
    private Double puntajeMinimo;
}
