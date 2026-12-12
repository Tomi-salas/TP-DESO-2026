package com.deso.api.cuestionario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.IRegistroEjecucionProcesoDAO;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.TipoCompetencia;
import com.deso.api.configuracion.ConfiguracionSistema;
import com.deso.api.configuracion.IConfiguracionDAO;
import com.deso.api.cuestionario.dto.AccesoCandidatoCuestionarioRequestDTO;
import com.deso.api.cuestionario.dto.BloqueCuestionarioDTO;
import com.deso.api.cuestionario.dto.CuestionarioDTO;
import com.deso.api.cuestionario.dto.RespuestaCandidatoDTO;
import com.deso.api.cuestionario.dto.ResultadoFinalizacionDTO;
import com.deso.api.cuestionario.dto.ResultadoGuardadoBloqueDTO;
import com.deso.api.cuestionario.state.EstadoActivoState;
import com.deso.api.cuestionario.state.EstadoCompletoState;
import com.deso.api.cuestionario.state.EstadoCuestionarioStateFactory;
import com.deso.api.cuestionario.state.EstadoEnProcesoState;
import com.deso.api.cuestionario.state.EstadoIncompletoState;
import com.deso.api.cuestionario.state.EstadoSinContestarState;
import com.deso.api.evaluacion.Evaluacion;
import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.IFactorDAO;
import com.deso.api.opcionrespuesta.ItemOpcion;
import com.deso.api.pregunta.IPreguntaDAO;
import com.deso.api.pregunta.Opcion;
import com.deso.api.pregunta.Pregunta;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.ICandidatoDAO;
import com.deso.api.usuario.Usuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDeCuestionarioTest {

    @Mock
    private ICuestionarioDAO cuestionarioDAO;
    @Mock
    private IConfiguracionDAO configuracionDAO;
    @Mock
    private IBloqueCuestionarioDAO bloqueCuestionarioDAO;
    @Mock
    private IRespuestaCandidatoDAO respuestaCandidatoDAO;
    @Mock
    private IResultadoFactorDAO resultadoFactorDAO;
    @Mock
    private IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    @Mock
    private IFactorDAO factorDAO;
    @Mock
    private IPreguntaDAO preguntaDAO;
    @Mock
    private ICandidatoDAO candidatoDAO;
    @Mock
    private IRegistroEjecucionProcesoDAO registroProcesoDAO;

    private EstadoCuestionarioStateFactory stateFactory;
    private GestorDeCuestionario gestor;
    private GestorDeFinalizacionCuestionarios gestorVencimientos;

    @BeforeEach
    void setUp() {
        stateFactory = new EstadoCuestionarioStateFactory(List.of(
                new EstadoActivoState(),
                new EstadoEnProcesoState(),
                new EstadoCompletoState(),
                new EstadoIncompletoState(),
                new EstadoSinContestarState()
        ));
        gestor = new GestorDeCuestionario(
                cuestionarioDAO,
                configuracionDAO,
                bloqueCuestionarioDAO,
                respuestaCandidatoDAO,
                resultadoFactorDAO,
                resultadoCompetenciaDAO,
                factorDAO,
                preguntaDAO,
                candidatoDAO,
                stateFactory);
        gestorVencimientos = new GestorDeFinalizacionCuestionarios(
                cuestionarioDAO, registroProcesoDAO, stateFactory);
    }

    @Test
    void accederConCredencialesYObtenerCuestionarioActivo_flujoVigenteYVencimientos() {
        Candidato cand = crearCandidato(5003);
        Cuestionario activo = crearCuestionarioBase(5, cand, EstadoCuestionario.ACTIVO);

        when(candidatoDAO.buscarActivoPorDocumento("DNI", "40333444")).thenReturn(Optional.of(cand));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(activo));
        when(configuracionDAO.obtener()).thenReturn(
                Optional.of(new ConfiguracionSistema(1, 30, 3, 72, 2, "INSTRUCCIONES TEST")));

        CuestionarioDTO dto = gestor.accederConCredenciales(
                AccesoCandidatoCuestionarioRequestDTO.builder()
                        .tipoDocumento("DNI")
                        .nroDocumento("40333444")
                        .claveAcceso("ABCD1234")
                        .build());

        assertEquals(EstadoCuestionario.ACTIVO, dto.getEstado());
        assertEquals(1, activo.getCantidadAccesos());
        assertNotNull(activo.getFechaHoraUltimoIngreso());

        // Clave incorrecta -> 401
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestor.accederConCredenciales(
                        AccesoCandidatoCuestionarioRequestDTO.builder()
                                .tipoDocumento("DNI")
                                .nroDocumento("40333444")
                                .claveAcceso("XXXX9999")
                                .build()));

        // Límite de accesos superado -> pasa a INCOMPLETO
        activo.setCantidadAccesos(3);
        CuestionarioDTO excedidoAccesos = gestor.obtenerCuestionarioActivo(5003);
        assertEquals(EstadoCuestionario.INCOMPLETO, excedidoAccesos.getEstado());

        // ACTIVO vencido (> 72h) -> pasa a SIN_CONTESTAR
        Cuestionario viejoActivo = crearCuestionarioBase(6, cand, EstadoCuestionario.ACTIVO);
        viejoActivo.setFechaCreacion(LocalDate.now().minusDays(5));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(viejoActivo));
        CuestionarioDTO sinContestar = gestor.obtenerCuestionarioActivo(5003);
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, sinContestar.getEstado());

        // EN_PROCESO vencido (> 30 min) -> pasa a INCOMPLETO
        Cuestionario vencidoEnProceso = crearCuestionarioBase(7, cand, EstadoCuestionario.EN_PROCESO);
        vencidoEnProceso.setFechaHoraInicio(LocalDateTime.now().minusMinutes(45));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(vencidoEnProceso));
        CuestionarioDTO incompleto = gestor.obtenerCuestionarioActivo(5003);
        assertEquals(EstadoCuestionario.INCOMPLETO, incompleto.getEstado());
    }

    @Test
    void iniciarYGuardarBloques_debeArmarConBuilderImpedirRetrocesoYCalcularPuntajes() {
        Candidato cand = crearCandidato(5003);
        Cuestionario cuestionario = crearCuestionarioBase(5, cand, EstadoCuestionario.ACTIVO);

        Factor factorEval = new Factor(1, 201,
                cuestionario.getEvaluacion().getPuesto().getCompetencias().getFirst().getCompetencia(),
                "POO", "DESC", 1, true);
        Factor factorNoEval = new Factor(2, 202,
                cuestionario.getEvaluacion().getPuesto().getCompetencias().getFirst().getCompetencia(),
                "SOLO UNA PREGUNTA", "DESC", 2, true);

        Pregunta p1 = crearPreguntaConOpciones(10, factorEval, 100, 6.0, 101, 4.0);
        Pregunta p2 = crearPreguntaConOpciones(11, factorEval, 200, 3.0, 201, 7.0);
        Pregunta pUnica = crearPreguntaConOpciones(12, factorNoEval, 300, 5.0, 301, 5.0);

        when(cuestionarioDAO.buscarPorId(5)).thenReturn(Optional.of(cuestionario));
        when(configuracionDAO.obtener()).thenReturn(
                Optional.of(new ConfiguracionSistema(1, 30, 3, 72, 1, "INSTRUCCIONES")));
        when(factorDAO.buscarPorCompetencia(101)).thenReturn(List.of(factorEval, factorNoEval));
        when(preguntaDAO.buscarPorFactor(201)).thenReturn(List.of(p1, p2));
        when(preguntaDAO.buscarPorFactor(202)).thenReturn(List.of(pUnica));

        List<BloqueCuestionario> bloquesPersistidos = new ArrayList<>();
        when(bloqueCuestionarioDAO.guardar(any(BloqueCuestionario.class))).thenAnswer(inv -> {
            BloqueCuestionario b = inv.getArgument(0);
            b.setIdBloqueCuestionario(b.getNumeroBloque());
            int seq = b.getNumeroBloque() * 10;
            for (BloquePregunta bp : b.getPreguntas()) {
                bp.setIdBloquePregunta(seq++);
            }
            bloquesPersistidos.add(b);
            return b;
        });
        when(bloqueCuestionarioDAO.buscarPorCuestionario(5)).thenAnswer(inv -> bloquesPersistidos);

        BloqueCuestionarioDTO primerBloque = gestor.iniciarCuestionario(5);
        assertEquals(EstadoCuestionario.EN_PROCESO, cuestionario.getEstado());
        assertEquals(1, primerBloque.getNumeroBloque());
        assertEquals(2, primerBloque.getTotalBloques());
        assertFalse(primerBloque.isEsUltimoBloque());

        // Intento de guardar sin responder -> MSG26_01
        ResultadoGuardadoBloqueDTO sinResponder =
                gestor.guardarRespuestasBloque(5, 1, List.of());
        assertTrue(sinResponder.isPreguntasSinResponder());
        assertEquals(GestorDeCuestionario.MSG26_01, sinResponder.getMensaje());

        // Intento de saltear al bloque 2 -> excepción
        assertThrows(
                ReglaNegocioException.class,
                () -> gestor.guardarRespuestasBloque(5, 2, List.of()));

        // Responder bloque 1 -> avanza a bloque 2 con MSG26_02 (Decisión #6)
        BloquePregunta bp1 = bloquesPersistidos.get(0).getPreguntas().getFirst();
        Opcion opElegida1 = bp1.getPregunta().getOpciones().getFirst();
        List<RespuestaCandidato> respuestasGuardadas = new ArrayList<>();
        when(respuestaCandidatoDAO.guardar(any(RespuestaCandidato.class))).thenAnswer(inv -> {
            RespuestaCandidato rc = inv.getArgument(0);
            respuestasGuardadas.add(rc);
            return rc;
        });

        ResultadoGuardadoBloqueDTO avance = gestor.guardarRespuestasBloque(
                5,
                1,
                List.of(RespuestaCandidatoDTO.builder()
                        .idBloquePregunta(bp1.getIdBloquePregunta())
                        .idOpcion(opElegida1.getIdOpcion())
                        .build()));
        assertFalse(avance.isPreguntasSinResponder());
        assertFalse(avance.isCuestionarioFinalizado());
        assertEquals("Ha respondido todas las preguntas del bloque 1 de 2", avance.getMensaje());
        assertNotNull(avance.getSiguienteBloque());
        assertEquals(2, avance.getSiguienteBloque().getNumeroBloque());

        // Intento de retroceder al bloque 1 ya completado -> excepción
        assertThrows(
                ReglaNegocioException.class,
                () -> gestor.guardarRespuestasBloque(5, 1, List.of()));

        // Responder bloque 2 (último) -> calcula puntajes y pasa a COMPLETO
        when(respuestaCandidatoDAO.buscarPorCuestionario(5)).thenAnswer(inv -> respuestasGuardadas);
        when(resultadoCompetenciaDAO.buscarPorCuestionario(5)).thenReturn(List.of());

        BloquePregunta bp2 = bloquesPersistidos.get(1).getPreguntas().getFirst();
        Opcion opElegida2 = bp2.getPregunta().getOpciones().getFirst();

        ResultadoGuardadoBloqueDTO cierre = gestor.guardarRespuestasBloque(
                5,
                2,
                List.of(RespuestaCandidatoDTO.builder()
                        .idBloquePregunta(bp2.getIdBloquePregunta())
                        .idOpcion(opElegida2.getIdOpcion())
                        .build()));

        assertTrue(cierre.isCuestionarioFinalizado());
        assertEquals(EstadoCuestionario.COMPLETO, cierre.getEstadoFinal());
        assertNull(cierre.getSiguienteBloque());

        ArgumentCaptor<ResultadoFactor> capFactor = ArgumentCaptor.forClass(ResultadoFactor.class);
        verify(resultadoFactorDAO).guardar(capFactor.capture());
        double esperado = (opElegida1.getPonderacion() + opElegida2.getPonderacion()) / 2.0;
        assertEquals(esperado, capFactor.getValue().getPuntajeObtenido(), 0.001);
        verify(resultadoCompetenciaDAO).guardar(any(ResultadoCompetencia.class));
    }

    @Test
    void cu32_finalizarCuestionariosVencidos_debeActualizarEstadosYRegistrarEjecucion() {
        Candidato cand = crearCandidato(5007);
        Cuestionario enProcesoVencido = crearCuestionarioBase(20, cand, EstadoCuestionario.EN_PROCESO);
        Cuestionario activoVencido = crearCuestionarioBase(21, cand, EstadoCuestionario.ACTIVO);

        when(cuestionarioDAO.buscarVencidos()).thenReturn(List.of(enProcesoVencido));
        when(cuestionarioDAO.buscarSinContestar()).thenReturn(List.of(activoVencido));

        ResultadoFinalizacionDTO res = gestorVencimientos.finalizarCuestionariosVencidos();
        assertEquals(1, res.getIncompletos());
        assertEquals(1, res.getSinContestar());
        assertEquals(EstadoCuestionario.INCOMPLETO, enProcesoVencido.getEstado());
        assertEquals(EstadoCuestionario.SIN_CONTESTAR, activoVencido.getEstado());
        verify(registroProcesoDAO, times(2)).guardar(any());
    }

    private Candidato crearCandidato(int legajo) {
        Usuario u = new Usuario();
        u.setIdUsuario(legajo);
        u.setNombre("MARTIN");
        u.setApellido("GOMEZ");
        u.setTipoDocumento("DNI");
        u.setNroDocumento("40333444");

        Candidato c = new Candidato();
        c.setIdRol(legajo);
        c.setLegajoCandidato(legajo);
        c.setEstaActivo(true);
        c.setUsuario(u);
        return c;
    }

    private Cuestionario crearCuestionarioBase(
            int idCuestionario, Candidato candidato, EstadoCuestionario estado) {
        Competencia comp = new Competencia();
        comp.setIdCompetencia(1);
        comp.setCodigo(101);
        comp.setNombre("BACKEND JAVA");
        comp.setDescripcion("DESC");
        comp.setTipo(TipoCompetencia.TECNICA);
        comp.setEstaActivo(true);

        Puesto puesto = new Puesto();
        puesto.setIdPuesto(1);
        puesto.setCodigo(301);
        puesto.setNombre("JAVA DEV");
        puesto.setNombreEmpresa("TECH SA");
        puesto.setDescripcion("DESC");
        puesto.setEstaActivo(true);
        puesto.agregarCompetencia(new PuestoCompetencia(1, puesto, comp, 3.5));

        Evaluacion ev = new Evaluacion();
        ev.setIdEvaluacion(1);
        ev.setNroEvaluacion(1);
        ev.setPuesto(puesto);
        ev.setFechaCreacion(LocalDate.now());
        ev.setHoraCreacion(LocalTime.now());

        Cuestionario c = new Cuestionario();
        c.setIdCuestionario(idCuestionario);
        c.setEvaluacion(ev);
        c.setCandidato(candidato);
        c.setClaveAcceso("ABCD1234");
        c.setEstado(estado);
        c.setFechaCreacion(LocalDate.now());
        c.setHoraCreacion(LocalTime.now().minusMinutes(5));
        c.setFechaHoraInicio(estado == EstadoCuestionario.EN_PROCESO ? LocalDateTime.now().minusMinutes(5) : null);
        c.setCantidadAccesos(0);
        c.setAccesosPermitidos(3);
        c.setTiempoMaximoMinutos(30);
        return c;
    }

    private Pregunta crearPreguntaConOpciones(
            int idPregunta, Factor factor, int idOp1, double pond1, int idOp2, double pond2) {
        Pregunta p = new Pregunta();
        p.setIdPregunta(idPregunta);
        p.setFactor(factor);
        p.setNombre("PREGUNTA " + idPregunta);
        p.setPregunta("¿ENUNCIADO " + idPregunta + "?");
        p.setEstaActiva(true);

        ItemOpcion item1 = new ItemOpcion(1, null, 1, "OPCION A");
        ItemOpcion item2 = new ItemOpcion(2, null, 2, "OPCION B");

        p.agregarOpcion(new Opcion(idOp1, p, item1, pond1, true));
        p.agregarOpcion(new Opcion(idOp2, p, item2, pond2, true));
        return p;
    }
}
