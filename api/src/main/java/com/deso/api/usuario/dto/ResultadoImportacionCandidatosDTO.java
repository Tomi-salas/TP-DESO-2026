package com.deso.api.usuario.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Resumen de resultados obtenidos al importar la nómina de candidatos desde un archivo CSV (CU06).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoImportacionCandidatosDTO {

    private int totalFilas;
    private int creados;
    private int actualizados;
    private int eliminados;
    private int sinCambios;
    private int cantidadErrores;
    private List<String> errores;
}