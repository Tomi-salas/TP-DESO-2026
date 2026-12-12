package com.deso.api.pregunta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.GestorDeCompetencias;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.GestorDeFactores;
import com.deso.api.opcionrespuesta.GestorOpcionesDeRespuestas;
import com.deso.api.opcionrespuesta.ItemOpcion;
import com.deso.api.opcionrespuesta.OpcionRespuesta;
import com.deso.api.pregunta.dto.OpcionDTO;
import com.deso.api.pregunta.dto.OperacionPreguntaResponseDTO;
import com.deso.api.pregunta.dto.PreguntaRequestDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDePreguntasTest {

    @Mock private IPreguntaDAO preguntaDAO;
    @Mock private GestorDeCompetencias gestorDeCompetencias;
    @Mock private GestorDeFactores gestorDeFactores;
    @Mock private GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;
    @Mock private GestorDeAuditoria gestorDeAuditoria;

    private GestorDePreguntas gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorDePreguntas(
                preguntaDAO,
                gestorDeCompetencias,
                gestorDeFactores,
                gestorOpcionesDeRespuestas,
                gestorDeAuditoria);
    }

    @Test
    void buscarPreguntas_sinCriterios_debeLanzarMSG020_06() {
        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> gestor.buscarPreguntas(null, null, "   "));
        assertEquals(GestorDePreguntas.MSG020_06, ex.getMessage());
    }

    @Test
    void altaPregunta_exitosa_yValidacionesDePonderacionYDuplicado() {
        Factor factor = crearFactor(201, "POO", 101, "BACKEND JAVA");
        OpcionRespuesta escala = crearEscala(1, 10, 11);

        PreguntaRequestDTO reqPonderacionMala = PreguntaRequestDTO.builder()
                .codigoFactor(201).nombre("p1").pregunta("¿p1?").idOpcionDeRespuesta(1)
                .opciones(List.of(
                        OpcionDTO.builder().idItemOpcion(10).ponderacion(5.0).build(),
                        OpcionDTO.builder().idItemOpcion(11).ponderacion(3.0).build()))
                .build();
        OperacionPreguntaResponseDTO respBadPond = gestor.altaPregunta(reqPonderacionMala);
        assertEquals(ResultadoAltaPregunta.PONDERACIONES_INVALIDAS, respBadPond.getResultado());
        verify(preguntaDAO, never()).guardar(any());

        PreguntaRequestDTO reqOk = PreguntaRequestDTO.builder()
                .codigoFactor(201).nombre("polimorfismo").pregunta("¿qué es polimorfismo?")
                .descripcion("opcional").idOpcionDeRespuesta(1).idUsuario(2)
                .opciones(List.of(
                        OpcionDTO.builder().idItemOpcion(10).ponderacion(2.5).build(),
                        OpcionDTO.builder().idItemOpcion(11).ponderacion(7.5).build()))
                .build();

        when(gestorDeFactores.obtenerFactor(201)).thenReturn(factor);
        when(preguntaDAO.existePorNombreEnFactor("POLIMORFISMO", 201)).thenReturn(true);
        assertEquals(ResultadoAltaPregunta.PREGUNTA_DUPLICADA,
                gestor.altaPregunta(reqOk).getResultado());

        when(preguntaDAO.existePorNombreEnFactor("POLIMORFISMO", 201)).thenReturn(false);
        when(preguntaDAO.existePorPreguntaEnFactor("¿QUÉ ES POLIMORFISMO?", 201)).thenReturn(false);
        when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(1)).thenReturn(escala);
        when(preguntaDAO.guardar(any(Pregunta.class))).thenAnswer(inv -> {
            Pregunta p = inv.getArgument(0);
            p.setIdPregunta(50);
            return p;
        });

        OperacionPreguntaResponseDTO respOk = gestor.altaPregunta(reqOk);
        assertEquals(ResultadoAltaPregunta.OK, respOk.getResultado());
        assertEquals("POLIMORFISMO", respOk.getPregunta().getNombre());
        verify(gestorDeAuditoria).registrar(eq(2), eq("ALTA"), eq("Pregunta"), eq(50));
    }

    @Test
    void modificarPregunta_alCambiarOpcionRespuesta_debeDesactivarOpcionesAnteriores() {
        Factor factor = crearFactor(201, "POO", 101, "BACKEND JAVA");
        OpcionRespuesta escalaVieja = crearEscala(1, 10, 11);
        OpcionRespuesta escalaNueva = crearEscala(2, 20, 21);

        Pregunta existente = new Pregunta();
        existente.setIdPregunta(7);
        existente.setFactor(factor);
        existente.setOpcionRespuesta(escalaVieja);
        existente.setNombre("VIEJA");
        existente.setPregunta("¿VIEJA?");
        existente.setEstaActiva(true);
        Opcion opVieja = new Opcion(1, existente, escalaVieja.getItems().get(0), 10.0, true);
        existente.agregarOpcion(opVieja);

        when(preguntaDAO.buscarPorId(7)).thenReturn(Optional.of(existente));
        when(preguntaDAO.existeOtraPorNombreEnFactor("NUEVA", 201, 7)).thenReturn(false);
        when(preguntaDAO.existeOtraPorPreguntaEnFactor("¿NUEVA?", 201, 7)).thenReturn(false);
        when(gestorOpcionesDeRespuestas.obtenerOpcionDeRespuesta(2)).thenReturn(escalaNueva);
        when(preguntaDAO.modificar(any(Pregunta.class))).thenAnswer(inv -> inv.getArgument(0));

        PreguntaRequestDTO req = PreguntaRequestDTO.builder()
                .nombre("nueva").pregunta("¿nueva?").idOpcionDeRespuesta(2).idUsuario(2)
                .opciones(List.of(
                        OpcionDTO.builder().idItemOpcion(20).ponderacion(4.0).build(),
                        OpcionDTO.builder().idItemOpcion(21).ponderacion(6.0).build()))
                .build();

        OperacionPreguntaResponseDTO resp = gestor.modificarPregunta(7, req);
        assertEquals(ResultadoAltaPregunta.OK, resp.getResultado());
        assertFalse(opVieja.getEstaActiva());
        assertEquals(2, existente.obtenerOpcionesActivas().size());
        verify(gestorDeAuditoria).registrar(eq(2), eq("MODIFICACION"), eq("Pregunta"), eq(7));
    }

    @Test
    void bajaPregunta_debeDarBajaLogicaYAuditar() {
        when(preguntaDAO.buscarPorId(404)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.bajaPregunta(404, 2));

        Pregunta activa = new Pregunta();
        activa.setIdPregunta(8);
        activa.setNombre("HERENCIA");
        activa.setEstaActiva(true);
        when(preguntaDAO.buscarPorId(8)).thenReturn(Optional.of(activa));

        String msg = gestor.bajaPregunta(8, 2);
        assertEquals("Los datos de la pregunta HERENCIA han sido eliminados del sistema.", msg);
        verify(preguntaDAO).eliminar(8);
        verify(gestorDeAuditoria).registrar(eq(2), eq("BAJA"), eq("Pregunta"), eq(8));
    }

    private Factor crearFactor(int codFact, String nomFact, int codComp, String nomComp) {
        Competencia c = new Competencia();
        c.setIdCompetencia(1);
        c.setCodigo(codComp);
        c.setNombre(nomComp);
        c.setEstaActivo(true);
        Factor f = new Factor();
        f.setIdFactor(1);
        f.setCodigo(codFact);
        f.setNombre(nomFact);
        f.setCompetencia(c);
        f.setEstaActivo(true);
        return f;
    }

    private OpcionRespuesta crearEscala(int id, int idItem1, int idItem2) {
        OpcionRespuesta orp = new OpcionRespuesta();
        orp.setIdOpcionRespuesta(id);
        orp.setNombre("ESCALA " + id);
        orp.setEstaActiva(true);
        orp.agregarItem(new ItemOpcion(idItem1, orp, 1, "BAJO"));
        orp.agregarItem(new ItemOpcion(idItem2, orp, 2, "ALTO"));
        return orp;
    }
}