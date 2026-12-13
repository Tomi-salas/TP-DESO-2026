package com.deso.api.usuario.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Datos de entrada para la autenticación de un Consultor (CU01).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudIngresoConsultorDTO implements CredencialesAutenticacion {

    @NotBlank(message = "El nombre de usuario es obligatorio")
    @Size(max = 15, message = "El nombre de usuario no puede superar los 15 caracteres")
    private String nombreUsuario;

    @NotBlank(message = "La contraseña es obligatoria")
    @Size(max = 20, message = "La contraseña no puede superar los 20 caracteres")
    private String contrasena;
}