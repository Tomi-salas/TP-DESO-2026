package com.deso.api.evaluacion.dto;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud para confirmar y persistir una nueva evaluación con sus cuestionarios en estado ACTIVO (CU25).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GenerarEvaluacionRequestDTO {

    private Integer codigoPuesto;
    private Integer idUsuario;

    @Valid
    @Builder.Default
    private List<ClavesCandidatoDTO> claves = new ArrayList<>();
}
