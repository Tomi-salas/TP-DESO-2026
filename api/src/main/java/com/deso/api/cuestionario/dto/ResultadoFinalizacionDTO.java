package com.deso.api.cuestionario.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumen estadístico de una ejecución del proceso automático de vencimientos (CU32).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoFinalizacionDTO {

    private int incompletos;
    private int sinContestar;
    private LocalDateTime fechaHoraEjecucion;
    private String detalle;
}
