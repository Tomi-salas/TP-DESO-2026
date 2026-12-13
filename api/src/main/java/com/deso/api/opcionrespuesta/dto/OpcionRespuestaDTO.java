package com.deso.api.opcionrespuesta.dto;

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
public class OpcionRespuestaDTO {

    private Integer idOpcionRespuesta;
    private String nombre;
    private String descripcion;
    private Boolean estaActiva;
    private Long cantidadPreguntas;
    private Boolean estructuraBloqueada;

    @Builder.Default
    private List<ItemOpcionDTO> items = new ArrayList<>();
}