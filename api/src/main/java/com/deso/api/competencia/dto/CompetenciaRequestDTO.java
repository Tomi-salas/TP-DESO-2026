package com.deso.api.competencia.dto;

import com.deso.api.competencia.TipoCompetencia;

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
public class CompetenciaRequestDTO {

    @NotNull(message = "El codigo de la competencia es obligatorio")
    @Min(value = 1, message = "El codigo de la competencia debe ser mayor a 0")
    private Integer codigo;

    @NotBlank(message = "El nombre de la competencia es obligatorio")
    @Size(max = 100, message = "El nombre no puede superar los 100 caracteres")
    private String nombre;

    @NotBlank(message = "La descripcion de la competencia es obligatoria")
    @Size(max = 500, message = "La descripcion no puede superar los 500 caracteres")
    private String descripcion;

    @Builder.Default
    private TipoCompetencia tipo = TipoCompetencia.TECNICA;

    private Integer idUsuario;
}