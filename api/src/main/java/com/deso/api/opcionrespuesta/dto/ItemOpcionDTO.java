package com.deso.api.opcionrespuesta.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemOpcionDTO {

    private Integer idItemOpcion;

    @NotNull(message = "El orden de visualizacion es obligatorio")
    @Min(value = 1, message = "El orden de visualizacion debe ser mayor a 0")
    private Integer ordenVisualizacion;

    @NotBlank(message = "La descripcion del item es obligatoria")
    @Size(max = 250, message = "La descripcion del item no puede superar los 250 caracteres")
    private String descripcion;
}