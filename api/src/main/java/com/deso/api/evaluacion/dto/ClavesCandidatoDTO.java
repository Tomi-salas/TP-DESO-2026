package com.deso.api.evaluacion.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO con los datos del candidato y su clave alfanumérica de 8 caracteres (Diagrama de Clases - CU25).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClavesCandidatoDTO {

    @NotBlank(message = "El apellido del candidato es obligatorio")
    private String apellido;

    @NotBlank(message = "El nombre del candidato es obligatorio")
    private String nombre;

    @NotBlank(message = "El tipo de documento es obligatorio")
    private String tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    private String nroDocumento;

    @NotNull(message = "El número de candidato (legajo) es obligatorio")
    private Integer nroCandidato;

    @NotBlank(message = "La clave de acceso es obligatoria")
    @Pattern(regexp = "^[A-Za-z0-9]{8}$", message = "La clave de acceso debe tener exactamente 8 caracteres alfanuméricos")
    private String claveAcceso;
}
