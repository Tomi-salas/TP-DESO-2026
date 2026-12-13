package com.deso.api.puesto.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PuestoDTO {

    private Integer idPuesto;
    private Integer codigo;
    private String nombre;
    private String nombreEmpresa;
    private String descripcion;
    private Boolean estaActivo;
    private List<CompetenciaPuestoDTO> competencias;
}