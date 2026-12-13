package com.deso.api.puesto.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompetenciaPuestoSolicitudDTO {

    private Integer idCompetencia;

    private Integer codigoCompetencia;

    @NotNull(message = "El puntaje mínimo es obligatorio")
    @DecimalMin(value = "0.0", message = "El puntaje mínimo debe ser mayor o igual a 0")
    @DecimalMax(value = "10.0", message = "El puntaje mínimo debe ser menor o igual a 10")
    private Double puntajeMinimo;
}