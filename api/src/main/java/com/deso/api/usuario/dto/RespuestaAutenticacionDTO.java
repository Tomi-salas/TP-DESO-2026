package com.deso.api.usuario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaAutenticacionDTO {

    private Integer idUsuario;
    private Integer idRol;
    private String rol; // "CONSULTOR" o "CANDIDATO"
    private String nombreUsuario;
    private String nombre;
    private String apellido;
    private String tipoDocumento;
    private String nroDocumento;
    private Integer legajo;
    private Integer idCuestionario; // Solo para CANDIDATO
}