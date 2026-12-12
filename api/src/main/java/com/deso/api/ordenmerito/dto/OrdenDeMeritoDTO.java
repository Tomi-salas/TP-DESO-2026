package com.deso.api.ordenmerito.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Estructura completa del reporte de Orden de Mérito con sus tres secciones diferenciadas:
 * Aprobados, Completos No Aprobados y Resto agrupado por estado (CU28).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrdenDeMeritoDTO {

    private Integer codigoPuesto;
    private String nombrePuesto;
    private String nombreEmpresa;
    private LocalDate fechaGeneracion;
    private String emitidoPor;
    private int cantidadPostulantes;

    @Builder.Default
    private List<String> evaluaciones = new ArrayList<>();

    @Builder.Default
    private List<LineaOrdenDeMeritoDTO> aprobados = new ArrayList<>();

    @Builder.Default
    private List<LineaOrdenDeMeritoDTO> noAprobados = new ArrayList<>();

    @Builder.Default
    private List<LineaOrdenDeMeritoDTO> resto = new ArrayList<>();

    @Builder.Default
    private List<LineaOrdenDeMeritoDTO> lineasRanking = new ArrayList<>();
}
