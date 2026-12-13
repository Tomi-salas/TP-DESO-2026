package com.deso.api.factor.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FactorDTO {

    private Integer idFactor;
    private Integer codigo;
    private String nombre;
    private String descripcion;
    private Integer codigoCompetencia;
    private String nombreCompetencia;
    private Integer nroOrden;
    private Long cantidadPreguntas;
    private Boolean estaActivo;
}