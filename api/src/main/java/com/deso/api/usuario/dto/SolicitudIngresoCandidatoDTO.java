package com.deso.api.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos de entrada para la autenticación de un Candidato (CU01).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudIngresoCandidatoDTO implements CredencialesAutenticacion {

    @NotBlank(message = "El tipo de documento es obligatorio")
    @Pattern(regexp = "^(?i)(DNI|LE|LC|PP)$", message = "El tipo de documento debe ser DNI, LE, LC o PP")
    private String tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    private String nroDocumento;

    @NotBlank(message = "La clave de acceso es obligatoria")
    @Size(min = 8, max = 8, message = "La clave de acceso debe tener exactamente 8 caracteres")
    private String claveAcceso;
}