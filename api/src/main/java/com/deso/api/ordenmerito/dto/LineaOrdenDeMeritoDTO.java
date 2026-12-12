package com.deso.api.ordenmerito.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Fila individual de un candidato dentro del reporte de Orden de Mérito (CU28 y Decisión #5).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LineaOrdenDeMeritoDTO {

    private Integer posicionRanking;
    private Integer nroEvaluacion;
    private String tipoDocumento;
    private String nroDocumento;
    private String nombreCandidato;
    private String apellidoCandidato;
    private Double puntajeFinal;
    private String estadoFinal;
    private boolean aprobado;
    private LocalDateTime fechaInicio;
    private LocalDateTime fechaFin;
    private LocalDateTime fechaUltimoIngreso;
    private Integer accesos;
}
