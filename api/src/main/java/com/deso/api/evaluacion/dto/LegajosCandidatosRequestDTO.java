package com.deso.api.evaluacion.dto;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud con la lista de legajos de candidatos seleccionados en CU25.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LegajosCandidatosRequestDTO {

    @Builder.Default
    private List<Integer> legajos = new ArrayList<>();
}
