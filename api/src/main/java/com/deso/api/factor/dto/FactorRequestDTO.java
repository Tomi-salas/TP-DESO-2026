package com.deso.api.factor.dto;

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
public class FactorRequestDTO {

    @NotNull(message = "El codigo de la competencia es obligatorio")
    private Integer codigoCompetencia;

    @NotNull(message = "El codigo del factor es obligatorio")
    @Min(value = 1, message = "El codigo del factor debe ser mayor a 0")
    private Integer codigo;

    @NotBlank(message = "El nombre del factor es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "La descripcion del factor es obligatoria")
    @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres")
    private String descripcion;

    @NotNull(message = "El numero de orden es obligatorio")
    @Min(value = 1, message = "El numero de orden debe ser mayor a 0")
    private Integer nroOrden;

    private Integer idUsuario;
}