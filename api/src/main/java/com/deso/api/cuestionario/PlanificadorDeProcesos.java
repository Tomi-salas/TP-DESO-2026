package com.deso.api.cuestionario;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Planificador periódico del sistema que ejecuta automáticamente el CU32 (Finalizar cuestionarios vencidos).
 */
@Component
public class PlanificadorDeProcesos {

    private final GestorDeFinalizacionCuestionarios gestorDeFinalizacion;

    public PlanificadorDeProcesos(GestorDeFinalizacionCuestionarios gestorDeFinalizacion) {
        this.gestorDeFinalizacion = gestorDeFinalizacion;
    }

    /**
     * Se ejecuta periódicamente cada 5 minutos para cerrar cuestionarios con tiempo expirado.
     */
    @Scheduled(fixedDelayString = "${app.scheduler.vencimientos-ms:300000}", initialDelayString = "${app.scheduler.initial-delay-ms:60000}")
    public void ejecutarFinalizarCuestionarios() {
        gestorDeFinalizacion.finalizarCuestionariosVencidos();
    }
}
