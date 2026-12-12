package com.deso.api.cuestionario.dto;

import com.deso.api.cuestionario.EstadoCuestionario;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO de cabecera e instrucciones del cuestionario activo/en proceso de un candidato (CU26).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CuestionarioDTO {

    private Integer idCuestionario;
    private Integer legajoCandidato;
    private String nombreCandidato;
    private String apellidoCandidato;
    private String nombrePuesto;
    private String nombreEmpresa;
    private EstadoCuestionario estado;
    private Integer tiempoMaximoMinutos;
    private LocalDateTime fechaReferencia;
    private Long segundosRestantes;
    private Integer cantidadAccesos;
    private Integer accesosPermitidos;
    private String textoInstrucciones;
    private String mensajeEstado;
}
