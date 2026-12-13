package com.deso.api.usuario.dto;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CandidatoDTO {

    private Integer idRol;
    private Integer idUsuario;
    private Integer legajoCandidato;
    private String nombre;
    private String apellido;
    private String tipoDocumento;
    private String nroDocumento;
    private LocalDate fechaNacimiento;
    private Character genero;
    private String nacionalidad;
    private String email;
    private String escolaridad;
    private Boolean estaActivo;
}