package com.deso.api.ordenmerito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.TipoCompetencia;
import com.deso.api.cuestionario.BloqueCuestionario;
import com.deso.api.cuestionario.BloquePregunta;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.cuestionario.IRespuestaCandidatoDAO;
import com.deso.api.cuestionario.IResultadoCompetenciaDAO;
import com.deso.api.cuestionario.RespuestaCandidato;
import com.deso.api.cuestionario.ResultadoCompetencia;
import com.deso.api.evaluacion.Evaluacion;
import com.deso.api.evaluacion.IEvaluacionDAO;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.opcionrespuesta.ItemOpcion;
import com.deso.api.ordenmerito.dto.EvaluacionDTO;
import com.deso.api.ordenmerito.dto.OrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.PuestoOrdenMeritoDTO;
import com.deso.api.pregunta.Opcion;
import com.deso.api.pregunta.Pregunta;
import com.deso.api.puesto.IPuestoDAO;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.IUsuarioDAO;
import com.deso.api.usuario.Usuario;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDeOrdenDeMeritoTest {

    @Mock
    private IPuestoDAO puestoDAO;
    @Mock
    private IEvaluacionDAO evaluacionDAO;
    @Mock
    private ICuestionarioDAO cuestionarioDAO;
    @Mock
    private IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    @Mock
    private IRespuestaCandidatoDAO respuestaCandidatoDAO;
    @Mock
    private IUsuarioDAO usuarioDAO;

    private GestorDeOrdenDeMerito gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorDeOrdenDeMerito(
                puestoDAO,
                evaluacionDAO,
                cuestionarioDAO,
                resultadoCompetenciaDAO,
                respuestaCandidatoDAO,
                usuarioDAO);
    }

    @Test
    void flujoCompletoOrdenDeMerito_debeClasificarCalcularEscala0a100YGenerarHtml() {
        Competencia c1 = crearCompetencia(1, 101, "BACKEND JAVA");
        Competencia c2 = crearCompetencia(2, 102, "TRABAJO EN EQUIPO");
        Puesto puesto = crearPuesto(301, "DESARROLLADOR JAVA SSR", c1, 3.5, c2, 3.5);

        Evaluacion ev = new Evaluacion();
        ev.setIdEvaluacion(1);
        ev.setNroEvaluacion(1);
        ev.setPuesto(puesto);
        ev.setFechaCreacion(LocalDate.of(2026, 11, 25));
        ev.setHoraCreacion(LocalTime.of(10, 0));

        Cuestionario sofia = crearCuestionario(1, ev, 5004, "SOFIA", "MARTINEZ", "40444555", EstadoCuestionario.COMPLETO, 1);
        Cuestionario diego = crearCuestionario(2, ev, 5005, "DIEGO", "LOPEZ", "40555666", EstadoCuestionario.COMPLETO, 2);
        Cuestionario valentina = crearCuestionario(3, ev, 5006, "VALENTINA", "DIAZ", "40666777", EstadoCuestionario.COMPLETO, 1);
        Cuestionario mateo = crearCuestionario(4, ev, 5007, "MATEO", "SANCHEZ", "40777888", EstadoCuestionario.SIN_CONTESTAR, 0);

        when(puestoDAO.buscarPorFiltros("", "", "")).thenReturn(List.of(puesto));
        when(puestoDAO.buscarPorCodigo(301)).thenReturn(Optional.of(puesto));
        when(evaluacionDAO.buscarPorPuesto(301)).thenReturn(List.of(ev));
        when(cuestionarioDAO.buscarPorEvaluacion(1)).thenReturn(List.of(diego, sofia, valentina, mateo));

        List<PuestoOrdenMeritoDTO> grillaPuestos = gestor.buscarPuestosParaOrdenMerito("", "", "");
        assertEquals(1, grillaPuestos.size());
        assertEquals(4, grillaPuestos.getFirst().getCantidadCandidatos());
        assertEquals(3, grillaPuestos.getFirst().getCantidadEvaluacionesCompletas());

        List<EvaluacionDTO> evaluaciones = gestor.seleccionarEvaluaciones(301);
        assertEquals(1, evaluaciones.size());
        assertEquals(4, evaluaciones.getFirst().getCantidadCuestionarios());

        // Respuestas con máximo posible = 6.0 por pregunta -> máximo por competencia = 6.0
        List<RespuestaCandidato> respuestasBase = crearRespuestasConMaximo6(c1, c2);
        when(respuestaCandidatoDAO.buscarPorCuestionario(1)).thenReturn(respuestasBase);
        when(respuestaCandidatoDAO.buscarPorCuestionario(2)).thenReturn(respuestasBase);
        when(respuestaCandidatoDAO.buscarPorCuestionario(3)).thenReturn(respuestasBase);

        when(resultadoCompetenciaDAO.buscarPorCuestionario(1)).thenReturn(List.of(
                new ResultadoCompetencia(1, sofia, c1, 6.0),
                new ResultadoCompetencia(2, sofia, c2, 6.0)));
        when(resultadoCompetenciaDAO.buscarPorCuestionario(2)).thenReturn(List.of(
                new ResultadoCompetencia(3, diego, c1, 4.5),
                new ResultadoCompetencia(4, diego, c2, 4.5)));
        when(resultadoCompetenciaDAO.buscarPorCuestionario(3)).thenReturn(List.of(
                new ResultadoCompetencia(5, valentina, c1, 2.0),
                new ResultadoCompetencia(6, valentina, c2, 4.5)));

        Usuario consultor = new Usuario();
        consultor.setIdUsuario(2);
        consultor.setNombre("TOMAS");
        consultor.setApellido("SALAS");
        consultor.setTipoDocumento("DNI");
        consultor.setNroDocumento("42100200");
        when(usuarioDAO.buscarPorId(2)).thenReturn(Optional.of(consultor));

        OrdenDeMeritoDTO orden = gestor.generarOrdenDeMerito(301, List.of(1), 2);
        assertEquals(4, orden.getCantidadPostulantes());
        assertEquals(2, orden.getAprobados().size());
        assertEquals(1, orden.getNoAprobados().size());
        assertEquals(1, orden.getResto().size());

        // 1° Sofia (100.00), 2° Diego (75.00)
        assertEquals("MARTINEZ", orden.getAprobados().get(0).getApellidoCandidato());
        assertEquals(1, orden.getAprobados().get(0).getPosicionRanking());
        assertEquals(100.0, orden.getAprobados().get(0).getPuntajeFinal(), 0.01);

        assertEquals("LOPEZ", orden.getAprobados().get(1).getApellidoCandidato());
        assertEquals(2, orden.getAprobados().get(1).getPosicionRanking());
        assertEquals(75.0, orden.getAprobados().get(1).getPuntajeFinal(), 0.01);

        // No Aprobada: Valentina (54.17)
        assertEquals("DIAZ", orden.getNoAprobados().getFirst().getApellidoCandidato());
        assertEquals(54.17, orden.getNoAprobados().getFirst().getPuntajeFinal(), 0.01);

        // Resto: Mateo SIN_CONTESTAR sin puntaje
        assertEquals("SANCHEZ", orden.getResto().getFirst().getApellidoCandidato());
        assertNull(orden.getResto().getFirst().getPuntajeFinal());
        assertEquals("SIN_CONTESTAR", orden.getResto().getFirst().getEstadoFinal());

        String html = gestor.imprimirOrdenDeMerito(orden);
        assertTrue(html.contains("Orden de Mérito"));
        assertTrue(html.contains("MARTINEZ"));
        assertTrue(html.contains("100,00") || html.contains("100.00"));
    }

    @Test
    void validacionesDeErrorEnOrdenDeMerito() {
        assertThrows(ReglaNegocioException.class, () -> gestor.seleccionarEvaluaciones(null));

        when(puestoDAO.buscarPorCodigo(404)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.seleccionarEvaluaciones(404));

        Competencia c1 = crearCompetencia(1, 101, "JAVA");
        Competencia c2 = crearCompetencia(2, 102, "EQUIPO");
        Puesto sinEval = crearPuesto(303, "QA", c1, 3.0, c2, 3.0);
        when(puestoDAO.buscarPorCodigo(303)).thenReturn(Optional.of(sinEval));
        when(evaluacionDAO.buscarPorPuesto(303)).thenReturn(List.of());
        assertThrows(ReglaNegocioException.class, () -> gestor.seleccionarEvaluaciones(303));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarOrdenDeMerito(303, List.of(1), null));

        Evaluacion ev = new Evaluacion();
        ev.setIdEvaluacion(10);
        when(evaluacionDAO.buscarPorPuesto(303)).thenReturn(List.of(ev));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarOrdenDeMerito(303, List.of(), null));
        assertThrows(ReglaNegocioException.class, () -> gestor.generarOrdenDeMerito(303, List.of(999), null));
        assertThrows(ReglaNegocioException.class, () -> gestor.imprimirOrdenDeMerito(null));
    }

    private Competencia crearCompetencia(int id, int codigo, String nombre) {
        Competencia c = new Competencia();
        c.setIdCompetencia(id);
        c.setCodigo(codigo);
        c.setNombre(nombre);
        c.setDescripcion("DESC");
        c.setTipo(TipoCompetencia.TECNICA);
        c.setEstaActivo(true);
        return c;
    }

    private Puesto crearPuesto(
            int codigo, String nombre, Competencia c1, double min1, Competencia c2, double min2) {
        Puesto p = new Puesto();
        p.setIdPuesto(1);
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setNombreEmpresa("TECH SA");
        p.setDescripcion("DESC");
        p.setEstaActivo(true);
        p.agregarCompetencia(new PuestoCompetencia(1, p, c1, min1));
        p.agregarCompetencia(new PuestoCompetencia(2, p, c2, min2));
        return p;
    }

    private Cuestionario crearCuestionario(
            int id,
            Evaluacion ev,
            int legajo,
            String nombre,
            String apellido,
            String dni,
            EstadoCuestionario estado,
            int accesos) {
        Usuario u = new Usuario();
        u.setIdUsuario(legajo);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setTipoDocumento("DNI");
        u.setNroDocumento(dni);

        Candidato cand = new Candidato();
        cand.setIdRol(legajo);
        cand.setLegajoCandidato(legajo);
        cand.setEstaActivo(true);
        cand.setUsuario(u);

        Cuestionario c = new Cuestionario();
        c.setIdCuestionario(id);
        c.setEvaluacion(ev);
        c.setCandidato(cand);
        c.setClaveAcceso("CLAVE00" + id);
        c.setEstado(estado);
        c.setFechaCreacion(LocalDate.of(2026, 11, 25));
        c.setHoraCreacion(LocalTime.of(10, 0));
        if (estado == EstadoCuestionario.COMPLETO) {
            c.setFechaHoraInicio(LocalDateTime.of(2026, 11, 25, 11, 0));
            c.setFechaFinalizacion(LocalDate.of(2026, 11, 25));
            c.setHoraFinalizacion(LocalTime.of(11, 20));
        }
        c.setCantidadAccesos(accesos);
        c.setAccesosPermitidos(3);
        c.setTiempoMaximoMinutos(30);
        return c;
    }

    private List<RespuestaCandidato> crearRespuestasConMaximo6(Competencia c1, Competencia c2) {
        Factor f1 = new Factor(1, 201, c1, "POO", "DESC", 1, true);
        Factor f2 = new Factor(2, 203, c2, "EQUIPO", "DESC", 1, true);

        return List.of(
                crearRespuesta(1, f1),
                crearRespuesta(2, f1),
                crearRespuesta(3, f2),
                crearRespuesta(4, f2)
        );
    }

    private RespuestaCandidato crearRespuesta(int idPregunta, Factor factor) {
        Pregunta p = new Pregunta();
        p.setIdPregunta(idPregunta);
        p.setFactor(factor);
        p.setNombre("P" + idPregunta);
        p.setPregunta("¿P" + idPregunta + "?");
        p.setEstaActiva(true);

        ItemOpcion it1 = new ItemOpcion(1, null, 1, "REGULAR");
        ItemOpcion it2 = new ItemOpcion(2, null, 2, "EXCELENTE");
        Opcion op1 = new Opcion(idPregunta * 10 + 1, p, it1, 4.0, true);
        Opcion op2 = new Opcion(idPregunta * 10 + 2, p, it2, 6.0, true);
        p.agregarOpcion(op1);
        p.agregarOpcion(op2);

        BloqueCuestionario bc = new BloqueCuestionario();
        bc.setNumeroBloque(1);
        BloquePregunta bp = new BloquePregunta(idPregunta, bc, p, 1, null);

        return new RespuestaCandidato(idPregunta, bp, op2, LocalDateTime.now());
    }
}
