package com.deso.api.puesto.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompetenciaPuestoDTO {

    private Integer idCompetencia;
    private Integer codigoCompetencia;
    private String nombreCompetencia;
    private Double puntajeMinimo;
}