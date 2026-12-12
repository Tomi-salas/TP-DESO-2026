package com.deso.api.pregunta.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionDTO {

    @NotNull(message = "El id del ítem de opción es obligatorio")
    private Integer idItemOpcion;

    private Integer ordenVisualizacion;
    private String descripcion;

    @NotNull(message = "La ponderación es obligatoria")
    private Double ponderacion;
}
