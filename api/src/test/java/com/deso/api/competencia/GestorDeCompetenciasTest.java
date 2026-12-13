package com.deso.api.competencia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.competencia.dto.CompetenciaRequestDTO;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDeCompetenciasTest {

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorDeCompetencias gestorDeCompetencias;

    @Test
    void darDeAltaCompetencia_debeGuardarNormalizadoYConTipoTecnicaPorDefectoCuandoTipoEsNulo() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(101)
                .nombre("  liderazgo tecnico  ")
                .descripcion("  capacidad de guiar equipos  ")
                .tipo(null)
                .build();

        when(competenciaDAO.buscarPorCodigo(101)).thenReturn(Optional.empty());
        when(competenciaDAO.existeNombreActivo("LIDERAZGO TECNICO", null)).thenReturn(false);
        when(competenciaDAO.guardar(any(Competencia.class))).thenAnswer(invocation -> {
            Competencia c = invocation.getArgument(0);
            c.setIdCompetencia(1);
            return c;
        });

        CompetenciaDTO resultado = gestorDeCompetencias.darDeAltaCompetencia(request);

        assertNotNull(resultado);
        assertEquals(1, resultado.getIdCompetencia());
        assertEquals(101, resultado.getCodigo());
        assertEquals("LIDERAZGO TECNICO", resultado.getNombre());
        assertEquals("CAPACIDAD DE GUIAR EQUIPOS", resultado.getDescripcion());
        assertEquals(TipoCompetencia.TECNICA, resultado.getTipo());
        assertTrue(Boolean.TRUE.equals(resultado.getEstaActivo()));
        verify(competenciaDAO).guardar(any(Competencia.class));
        verify(gestorDeAuditoria).registrar(null, "ALTA", "Competencia", 1);
    }

    @Test
    void darDeAltaCompetencia_debeRespetarTipoActitudinalCuandoSeIndica() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(202)
                .nombre("Trabajo en equipo")
                .descripcion("Colaboracion efectiva")
                .tipo(TipoCompetencia.ACTITUDINAL)
                .build();

        when(competenciaDAO.buscarPorCodigo(202)).thenReturn(Optional.empty());
        when(competenciaDAO.existeNombreActivo("TRABAJO EN EQUIPO", null)).thenReturn(false);
        when(competenciaDAO.guardar(any(Competencia.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CompetenciaDTO resultado = gestorDeCompetencias.darDeAltaCompetencia(request);

        assertEquals(TipoCompetencia.ACTITUDINAL, resultado.getTipo());
        assertEquals("TRABAJO EN EQUIPO", resultado.getNombre());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiRequestEsNulo() {
        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(null));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiCodigoEsNulo() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(null)
                .nombre("Liderazgo")
                .descripcion("Descripcion valida")
                .build();

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(request));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiNombreEstaEnBlanco() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(101)
                .nombre("   ")
                .descripcion("Descripcion valida")
                .build();

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(request));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiDescripcionEstaEnBlanco() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(101)
                .nombre("Liderazgo")
                .descripcion("  ")
                .build();

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(request));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiCodigoYaExiste() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(101)
                .nombre("Liderazgo")
                .descripcion("Descripcion valida")
                .build();

        when(competenciaDAO.buscarPorCodigo(101)).thenReturn(Optional.of(new Competencia()));

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(request));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaCompetencia_debeLanzarExcepcionSiNombreActivoYaExiste() {
        CompetenciaRequestDTO request = CompetenciaRequestDTO.builder()
                .codigo(101)
                .nombre("Liderazgo")
                .descripcion("Descripcion valida")
                .build();

        when(competenciaDAO.buscarPorCodigo(101)).thenReturn(Optional.empty());
        when(competenciaDAO.existeNombreActivo("LIDERAZGO", null)).thenReturn(true);

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.darDeAltaCompetencia(request));
        verify(competenciaDAO, never()).guardar(any());
    }

    @Test
    void buscarCompetencias_debeRetornarListaMapeada() {
        Competencia c1 = new Competencia();
        c1.setIdCompetencia(1);
        c1.setCodigo(101);
        c1.setNombre("JAVA");
        c1.setDescripcion("BACKEND");
        c1.setTipo(TipoCompetencia.TECNICA);
        c1.setEstaActivo(true);

        when(competenciaDAO.buscarPorNombre("JAVA")).thenReturn(List.of(c1));

        List<CompetenciaDTO> lista = gestorDeCompetencias.buscarCompetencias("JAVA");

        assertEquals(1, lista.size());
        assertEquals("JAVA", lista.get(0).getNombre());
    }

    @Test
    void obtenerCompetenciaActivaPorCodigo_debeLanzarRecursoNoEncontradoSiNoExiste() {
        when(competenciaDAO.buscarPorCodigo(999)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(999));
    }

    @Test
    void obtenerCompetenciaActivaPorCodigo_debeLanzarReglaNegocioSiEstaInactiva() {
        Competencia inactiva = new Competencia();
        inactiva.setCodigo(101);
        inactiva.setEstaActivo(false);

        when(competenciaDAO.buscarPorCodigo(101)).thenReturn(Optional.of(inactiva));

        assertThrows(ReglaNegocioException.class,
                () -> gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101));
    }

    @Test
    void buscarCompetenciaPorCodigo_debeRetornarDTOCuandoEstaActiva() {
        Competencia activa = new Competencia();
        activa.setIdCompetencia(5);
        activa.setCodigo(105);
        activa.setNombre("ARQUITECTURA");
        activa.setDescripcion("DISENO DE SISTEMAS");
        activa.setTipo(TipoCompetencia.TECNICA);
        activa.setEstaActivo(true);

        when(competenciaDAO.buscarPorCodigo(105)).thenReturn(Optional.of(activa));

        CompetenciaDTO dto = gestorDeCompetencias.buscarCompetenciaPorCodigo(105);

        assertEquals(5, dto.getIdCompetencia());
        assertEquals("ARQUITECTURA", dto.getNombre());
    }
}
