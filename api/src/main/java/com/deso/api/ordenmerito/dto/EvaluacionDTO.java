package com.deso.api.ordenmerito.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representación de una evaluación seleccionable de un puesto para emitir Orden de Mérito (CU28 - Pasos 5 y 6).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluacionDTO {

    private Integer idEvaluacion;
    private Integer nroEvaluacion;
    private String nombrePuesto;
    private LocalDate fechaCreacion;
    private int cantidadCuestionarios;
    private int cantidadCompletos;
}
