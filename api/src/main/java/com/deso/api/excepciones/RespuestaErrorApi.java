package com.deso.api.excepciones;

import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaErrorApi {
    private LocalDateTime fechaHora;
    private int estadoHttp;
    private String motivo;
    private String mensaje;
    private String ruta;
    private Map<String, String> erroresPorCampo;
}