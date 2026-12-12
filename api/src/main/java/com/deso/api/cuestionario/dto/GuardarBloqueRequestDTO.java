package com.deso.api.cuestionario.dto;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud para guardar las respuestas de un bloque específico del cuestionario (CU26).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GuardarBloqueRequestDTO {

    @Valid
    @Builder.Default
    private List<RespuestaCandidatoDTO> respuestas = new ArrayList<>();
}
