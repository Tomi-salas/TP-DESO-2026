package com.deso.api.cuestionario;

import com.deso.api.auditoria.IRegistroEjecucionProcesoDAO;
import com.deso.api.auditoria.RegistroEjecucionProceso;
import com.deso.api.cuestionario.dto.ResultadoFinalizacionDTO;
import com.deso.api.cuestionario.state.EstadoCuestionarioStateFactory;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor del CU32 — Finalizar Cuestionarios Vencidos (actor Sistema).
 * Transiciona cuestionarios EN_PROCESO vencidos a INCOMPLETO y cuestionarios ACTIVO vencidos a SIN_CONTESTAR
 * utilizando el Patrón State, registrando cada ejecución en {@code registro_ejecucion_proceso}.
 */
@Service
@Transactional
public class GestorDeFinalizacionCuestionarios {

    private static final String NOMBRE_PROCESO = "FINALIZAR_CUESTIONARIOS_VENCIDOS";

    private final ICuestionarioDAO cuestionarioDAO;
    private final IRegistroEjecucionProcesoDAO registroProcesoDAO;
    private final EstadoCuestionarioStateFactory stateFactory;

    public GestorDeFinalizacionCuestionarios(
            ICuestionarioDAO cuestionarioDAO,
            IRegistroEjecucionProcesoDAO registroProcesoDAO,
            EstadoCuestionarioStateFactory stateFactory) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.registroProcesoDAO = registroProcesoDAO;
        this.stateFactory = stateFactory;
    }

    public ResultadoFinalizacionDTO finalizarCuestionariosVencidos() {
        registrarEjecucion("INICIO", "Inicio de barrido automático de cuestionarios vencidos");

        LocalDateTime ahora = LocalDateTime.now();

        List<Cuestionario> vencidosEnProceso = cuestionarioDAO.buscarVencidos();
        for (Cuestionario c : vencidosEnProceso) {
            stateFactory.obtenerState(c).marcarIncompleto(c, ahora);
            cuestionarioDAO.modificar(c);
        }

        List<Cuestionario> vencidosSinContestar = cuestionarioDAO.buscarSinContestar();
        for (Cuestionario c : vencidosSinContestar) {
            stateFactory.obtenerState(c).marcarSinContestar(c, ahora);
            cuestionarioDAO.modificar(c);
        }

        String detalle = "Cuestionarios pasados a INCOMPLETO: " + vencidosEnProceso.size()
                + " | Pasados a SIN_CONTESTAR: " + vencidosSinContestar.size();
        registrarEjecucion("FIN", detalle);

        return ResultadoFinalizacionDTO.builder()
                .incompletos(vencidosEnProceso.size())
                .sinContestar(vencidosSinContestar.size())
                .fechaHoraEjecucion(ahora)
                .detalle(detalle)
                .build();
    }

    public void registrarEjecucion(String accion, String detalle) {
        RegistroEjecucionProceso registro = new RegistroEjecucionProceso();
        registro.setProceso(NOMBRE_PROCESO);
        registro.setAccion(accion);
        registro.setFecha(LocalDate.now());
        registro.setHora(LocalTime.now());
        registro.setDetalle(detalle);
        registroProcesoDAO.guardar(registro);
    }
}
