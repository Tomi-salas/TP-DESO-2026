package com.deso.api.cuestionario.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Credenciales de acceso directo de un candidato a su cuestionario (permite operar CU26 de forma autónoma
 * o combinada con CU01).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccesoCandidatoCuestionarioRequestDTO {

    @NotBlank(message = "El tipo de documento es obligatorio")
    private String tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    private String nroDocumento;

    @NotBlank(message = "La clave de acceso es obligatoria")
    private String claveAcceso;
}
