package com.deso.api.competencia.dto;

import com.deso.api.competencia.TipoCompetencia;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompetenciaDTO {

    private Integer idCompetencia;
    private Integer codigo;
    private String nombre;
    private String descripcion;
    private TipoCompetencia tipo;
    private Boolean estaActivo;
}