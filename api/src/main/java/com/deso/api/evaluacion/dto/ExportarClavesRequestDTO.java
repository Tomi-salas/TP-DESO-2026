package com.deso.api.evaluacion.dto;

import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Solicitud para exportar a Excel (.xls) la nómina de candidatos evaluados con sus claves de acceso (CU25).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExportarClavesRequestDTO {

    private String nombreFuncion;

    @Valid
    @Builder.Default
    private List<ClavesCandidatoDTO> claves = new ArrayList<>();
}
