package com.deso.api.pregunta.dto;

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
public class PreguntaDTO {

    private Integer idPregunta;
    private String nombre;
    private String pregunta;
    private String descripcion;
    private Integer codigoCompetencia;
    private String nombreCompetencia;
    private Integer codigoFactor;
    private String nombreFactor;
    private Integer idOpcionDeRespuesta;
    private String nombreOpcionDeRespuesta;

    @Builder.Default
    private List<OpcionDTO> opciones = new ArrayList<>();
}