package com.deso.api.factor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.GestorDeCompetencias;
import com.deso.api.competencia.TipoCompetencia;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.dto.FactorDTO;
import com.deso.api.factor.dto.FactorRequestDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDeFactoresTest {

    @Mock
    private IFactorDAO factorDAO;

    @Mock
    private GestorDeCompetencias gestorDeCompetencias;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorDeFactores gestorDeFactores;

    private Competencia competenciaActiva() {
        Competencia c = new Competencia();
        c.setIdCompetencia(1);
        c.setCodigo(101);
        c.setNombre("LIDERAZGO");
        c.setDescripcion("GESTION DE EQUIPOS");
        c.setTipo(TipoCompetencia.TECNICA);
        c.setEstaActivo(true);
        return c;
    }

    @Test
    void darDeAltaFactor_debeGuardarNormalizadoCuandoDatosSonValidos() {
        FactorRequestDTO request = FactorRequestDTO.builder()
                .codigoCompetencia(101)
                .codigo(201)
                .nombre("  comunicacion asertiva  ")
                .descripcion("  expresar ideas con claridad  ")
                .nroOrden(1)
                .build();

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(competenciaActiva());
        when(factorDAO.buscarPorCodigo(201)).thenReturn(Optional.empty());
        when(factorDAO.existeNombreActivoEnCompetencia("COMUNICACION ASERTIVA", 101, null)).thenReturn(false);
        when(factorDAO.existeOrdenActivoEnCompetencia(101, 1, null)).thenReturn(false);
        when(factorDAO.guardar(any(Factor.class))).thenAnswer(invocation -> {
            Factor f = invocation.getArgument(0);
            f.setIdFactor(10);
            return f;
        });
        when(factorDAO.contarPreguntasActivas(10)).thenReturn(3L);

        FactorDTO resultado = gestorDeFactores.darDeAltaFactor(request);

        assertNotNull(resultado);
        assertEquals(10, resultado.getIdFactor());
        assertEquals(201, resultado.getCodigo());
        assertEquals("COMUNICACION ASERTIVA", resultado.getNombre());
        assertEquals("EXPRESAR IDEAS CON CLARIDAD", resultado.getDescripcion());
        assertEquals(101, resultado.getCodigoCompetencia());
        assertEquals("LIDERAZGO", resultado.getNombreCompetencia());
        assertEquals(1, resultado.getNroOrden());
        assertEquals(3L, resultado.getCantidadPreguntas());
        assertEquals(true, resultado.getEstaActivo());
        verify(factorDAO).guardar(any(Factor.class));
        verify(gestorDeAuditoria).registrar(null, "ALTA", "Factor", 10);
    }

    @Test
    void darDeAltaFactor_debeRechazarRequestNuloCamposFaltantesOCompetenciaInvalida() {
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(null));

        FactorRequestDTO sinCodigoComp = FactorRequestDTO.builder()
                .codigo(201).nombre("Factor").descripcion("Desc").nroOrden(1).build();
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(sinCodigoComp));

        FactorRequestDTO sinCodigo = FactorRequestDTO.builder()
                .codigoCompetencia(101).nombre("Factor").descripcion("Desc").nroOrden(1).build();
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(sinCodigo));

        FactorRequestDTO sinNombre = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("  ").descripcion("Desc").nroOrden(1).build();
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(sinNombre));

        FactorRequestDTO sinDesc = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("Factor").descripcion("  ").nroOrden(1).build();
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(sinDesc));

        FactorRequestDTO compInexistente = FactorRequestDTO.builder()
                .codigoCompetencia(999).codigo(201).nombre("Factor").descripcion("Desc").nroOrden(1).build();
        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(999))
                .thenThrow(new RecursoNoEncontradoException("No encontrada"));
        assertThrows(RecursoNoEncontradoException.class, () -> gestorDeFactores.darDeAltaFactor(compInexistente));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaFactor_debeLanzarExcepcionSiNroOrdenEsMenorOIgualACero() {
        FactorRequestDTO request = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("Factor").descripcion("Descripcion").nroOrden(0).build();

        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(request));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaFactor_debeLanzarExcepcionSiCodigoYaExiste() {
        FactorRequestDTO request = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("Factor").descripcion("Descripcion").nroOrden(1).build();

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(competenciaActiva());
        when(factorDAO.buscarPorCodigo(201)).thenReturn(Optional.of(new Factor()));

        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(request));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaFactor_debeLanzarExcepcionSiNombreDuplicadoEnCompetencia() {
        FactorRequestDTO request = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("Factor").descripcion("Descripcion").nroOrden(1).build();

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(competenciaActiva());
        when(factorDAO.buscarPorCodigo(201)).thenReturn(Optional.empty());
        when(factorDAO.existeNombreActivoEnCompetencia("FACTOR", 101, null)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(request));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void darDeAltaFactor_debeLanzarExcepcionSiOrdenDuplicadoEnCompetencia() {
        FactorRequestDTO request = FactorRequestDTO.builder()
                .codigoCompetencia(101).codigo(201).nombre("Factor").descripcion("Descripcion").nroOrden(1).build();

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(competenciaActiva());
        when(factorDAO.buscarPorCodigo(201)).thenReturn(Optional.empty());
        when(factorDAO.existeNombreActivoEnCompetencia("FACTOR", 101, null)).thenReturn(false);
        when(factorDAO.existeOrdenActivoEnCompetencia(101, 1, null)).thenReturn(true);

        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.darDeAltaFactor(request));
        verify(factorDAO, never()).guardar(any());
    }

    @Test
    void buscarFactoresPorCompetencia_debeRetornarFactoresMapeados() {
        Competencia comp = competenciaActiva();
        Factor f = new Factor();
        f.setIdFactor(2);
        f.setCodigo(202);
        f.setCompetencia(comp);
        f.setNombre("ANALISIS");
        f.setDescripcion("ANALISIS CRITICO");
        f.setNroOrden(2);
        f.setEstaActivo(true);

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(comp);
        when(factorDAO.buscarPorCompetencia(101)).thenReturn(List.of(f));
        when(factorDAO.contarPreguntasActivas(2)).thenReturn(0L);

        List<FactorDTO> lista = gestorDeFactores.buscarFactoresPorCompetencia(101);

        assertEquals(1, lista.size());
        assertEquals("ANALISIS", lista.getFirst().getNombre());
    }

    @Test
    void buscarFactores_debeFiltrarConYsinCodigoCompetencia() {
        Competencia comp = competenciaActiva();
        Factor f1 = new Factor();
        f1.setIdFactor(2);
        f1.setCodigo(202);
        f1.setCompetencia(comp);
        f1.setNombre("ANALISIS");
        f1.setDescripcion("ANALISIS CRITICO");
        f1.setNroOrden(2);
        f1.setEstaActivo(true);

        Factor f2 = new Factor();
        f2.setIdFactor(3);
        f2.setCodigo(203);
        f2.setCompetencia(comp);
        f2.setNombre("LIDERAZGO OPERATIVO");
        f2.setDescripcion("DESC");
        f2.setNroOrden(3);
        f2.setEstaActivo(true);

        when(gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(101)).thenReturn(comp);
        when(factorDAO.buscarPorCompetencia(101)).thenReturn(List.of(f1, f2));
        when(factorDAO.contarPreguntasActivas(2)).thenReturn(1L);
        when(factorDAO.contarPreguntasActivas(3)).thenReturn(0L);

        // Con codigoCompetencia exacto + filtroNombre
        List<FactorDTO> filtrados = gestorDeFactores.buscarFactores("ana", 101);
        assertEquals(1, filtrados.size());
        assertEquals("ANALISIS", filtrados.getFirst().getNombre());

        // Con codigoCompetencia exacto sin filtroNombre
        List<FactorDTO> todosDeComp = gestorDeFactores.buscarFactores(null, 101);
        assertEquals(2, todosDeComp.size());

        // Sin codigoCompetencia (usa buscarPorFiltros)
        when(factorDAO.buscarPorFiltros(null, "ANA")).thenReturn(List.of(f1));
        List<FactorDTO> sinComp = gestorDeFactores.buscarFactores("ANA", null);
        assertEquals(1, sinComp.size());
        assertEquals(1L, sinComp.getFirst().getCantidadPreguntas());
    }
    @Test
    void obtenerFactor_debeRetornarFactorActivoOLanzarExcepciones() {
        when(factorDAO.buscarPorCodigo(999)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> gestorDeFactores.obtenerFactor(999));

        Factor inactivo = new Factor();
        inactivo.setCodigo(205);
        inactivo.setEstaActivo(false);
        when(factorDAO.buscarPorCodigo(205)).thenReturn(Optional.of(inactivo));
        assertThrows(ReglaNegocioException.class, () -> gestorDeFactores.obtenerFactor(205));

        Factor activo = new Factor();
        activo.setCodigo(206);
        activo.setEstaActivo(true);
        when(factorDAO.buscarPorCodigo(206)).thenReturn(Optional.of(activo));
        assertEquals(activo, gestorDeFactores.obtenerFactor(206));
    }
}