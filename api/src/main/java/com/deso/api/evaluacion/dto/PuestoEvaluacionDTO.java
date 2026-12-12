package com.deso.api.evaluacion.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representación de un puesto o función laboral y sus competencias requeridas en CU25.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PuestoEvaluacionDTO {

    private Integer codigo;
    private String nombre;
    private String nombreEmpresa;
    private String descripcion;

    @Builder.Default
    private List<PuestoCompetenciaResumenDTO> competencias = new ArrayList<>();
}
