package com.deso.api.cuestionario.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Par (idBloquePregunta, idOpcion) enviado por el candidato al responder una pregunta del bloque (CU26).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RespuestaCandidatoDTO {

    @NotNull(message = "El identificador de la pregunta del bloque es obligatorio")
    private Integer idBloquePregunta;

    private Integer idOpcion;
}
