package com.deso.api.evaluacion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos resumidos de un candidato activo para su búsqueda y selección en CU25.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CandidatoParaEvaluarDTO {

    private Integer legajo;
    private String nombre;
    private String apellido;
    private String tipoDocumento;
    private String nroDocumento;
    private String email;
}
