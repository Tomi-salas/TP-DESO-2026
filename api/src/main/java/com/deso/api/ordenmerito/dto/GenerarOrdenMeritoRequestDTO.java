package com.deso.api.ordenmerito.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud para generar el Orden de Mérito de un puesto a partir de las evaluaciones seleccionadas (CU28).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerarOrdenMeritoRequestDTO {

    private Integer idUsuario;

    @Builder.Default
    private List<Integer> idsEvaluaciones = new ArrayList<>();
}
