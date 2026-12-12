package com.deso.api.usuario;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoImportacionCandidatosDTO {

    private int totalFilas;
    private int creados;
    private int actualizados;
    private int eliminados;
    private int cantidadErrores;
    private List<String> errores;
}