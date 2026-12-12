package com.deso.api.pregunta.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PreguntaRequestDTO {

    private Integer codigoFactor;

    @NotBlank(message = "Este campo es obligatorio")
    @Size(max = 100, message = "El campo excede su longitud máxima")
    private String nombre;

    @NotBlank(message = "Este campo es obligatorio")
    @Size(max = 500, message = "El campo excede su longitud máxima")
    private String pregunta;

    @Size(max = 500, message = "El campo excede su longitud máxima")
    private String descripcion;

    @NotNull(message = "Este campo es obligatorio")
    private Integer idOpcionDeRespuesta;

    @NotEmpty(message = "Debe informar las ponderaciones de las opciones")
    @Valid
    @Builder.Default
    private List<OpcionDTO> opciones = new ArrayList<>();

    private Integer idUsuario;
}
