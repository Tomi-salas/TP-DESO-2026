package com.deso.api.ordenmerito.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Fila de la grilla de búsqueda de puestos para emitir Orden de Mérito (CU28 - Pasos 1 a 4).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PuestoOrdenMeritoDTO {

    private Integer codigo;
    private String nombre;
    private String nombreEmpresa;
    private int cantidadCandidatos;
    private int cantidadEvaluacionesCompletas;

    @Builder.Default
    private List<String> candidatos = new ArrayList<>();

    @Builder.Default
    private List<String> evaluacionesCompletas = new ArrayList<>();
}
