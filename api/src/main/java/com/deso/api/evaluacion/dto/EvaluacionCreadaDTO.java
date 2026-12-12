package com.deso.api.evaluacion.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Respuesta tras persistir exitosamente una evaluación y sus cuestionarios en CU25.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluacionCreadaDTO {

    private Integer idEvaluacion;
    private Integer nroEvaluacion;
    private Integer codigoPuesto;
    private String nombrePuesto;
    private String nombreEmpresa;
    private int cantidadCuestionarios;
    private String mensaje;
    private String nombreArchivoSugerido;

    @Builder.Default
    private List<ClavesCandidatoDTO> claves = new ArrayList<>();
}
