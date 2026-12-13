package com.deso.api.puesto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.ICompetenciaDAO;
import com.deso.api.excepciones.ConflictoNegocioException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.puesto.dto.CompetenciaPuestoSolicitudDTO;
import com.deso.api.puesto.dto.PuestoDTO;
import com.deso.api.puesto.dto.SolicitudAltaPuestoDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorPuestosTest {

    @Mock
    private IPuestoDAO puestoDAO;

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorPuestos gestorPuestos;

    @Test
    void darDeAltaPuesto_exitosoPorIdYPorCodigoCompetenciaYRegistraAuditoria() {
        Competencia comp1 = crearCompetencia(1, 101, "JAVA", true);
        Competencia comp2 = crearCompetencia(2, 102, "SQL", true);

        SolicitudAltaPuestoDTO solicitud = new SolicitudAltaPuestoDTO(
                500,
                "  Desarrollador Backend  ",
                "  Tech Corp ",
                "  Desarrollo de APIs REST  ",
                List.of(
                        new CompetenciaPuestoSolicitudDTO(1, null, 8.0),
                        new CompetenciaPuestoSolicitudDTO(null, 102, 6.5)
                ),
                2
        );

        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("DESARROLLADOR BACKEND", "TECH CORP", null)).thenReturn(false);
        when(competenciaDAO.buscarPorId(1)).thenReturn(Optional.of(comp1));
        when(competenciaDAO.buscarPorCodigo(102)).thenReturn(Optional.of(comp2));
        when(puestoDAO.guardar(any(Puesto.class))).thenAnswer(inv -> {
            Puesto p = inv.getArgument(0);
            p.setIdPuesto(10);
            return p;
        });

        PuestoDTO resultado = gestorPuestos.darDeAltaPuesto(solicitud);

        assertEquals(10, resultado.getIdPuesto());
        assertEquals(500, resultado.getCodigo());
        assertEquals("DESARROLLADOR BACKEND", resultado.getNombre());
        assertEquals("TECH CORP", resultado.getNombreEmpresa());
        assertTrue(resultado.getEstaActivo());
        assertEquals(2, resultado.getCompetencias().size());
        assertEquals("JAVA", resultado.getCompetencias().get(0).getNombreCompetencia());
        assertEquals(6.5, resultado.getCompetencias().get(1).getPuntajeMinimo());
        verify(puestoDAO).guardar(any(Puesto.class));
        verify(gestorDeAuditoria).registrar(2, "ALTA", "Puesto", 10);
    }

    @Test
    void darDeAltaPuesto_validacionesBasicasInvalidas_lanzaReglaNegocio() {
        SolicitudAltaPuestoDTO codigoInvalido = new SolicitudAltaPuestoDTO(
                0, "Dev", "Empresa", "Desc",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0)),
                null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(codigoInvalido));

        SolicitudAltaPuestoDTO nombreVacio = new SolicitudAltaPuestoDTO(
                501, "   ", "Empresa", "Desc",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0)),
                null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(nombreVacio));

        SolicitudAltaPuestoDTO sinCompetencias = new SolicitudAltaPuestoDTO(
                502, "Dev", "Empresa", "Desc", List.of(), null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(sinCompetencias));
    }

    @Test
    void darDeAltaPuesto_codigoDuplicado_lanzaConflicto() {
        SolicitudAltaPuestoDTO solicitud = crearSolicitudBase(500);
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.of(new Puesto()));

        assertThrows(ConflictoNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
    }

    @Test
    void darDeAltaPuesto_nombreActivoEnMismaEmpresa_lanzaConflicto() {
        SolicitudAltaPuestoDTO solicitud = crearSolicitudBase(500);
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
    }

    @Test
    void darDeAltaPuesto_puntajeFueraDeRango_lanzaReglaNegocio() {
        SolicitudAltaPuestoDTO solicitud = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 11.0)),
                null
        );
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(false);

        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
    }

    @Test
    void darDeAltaPuesto_competenciaInexistenteOInactivaODuplicada_lanzaError() {
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(false);

        // Sin ID ni código
        SolicitudAltaPuestoDTO sinReferencia = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(null, null, 5.0)),
                null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(sinReferencia));

        // Inexistente por ID
        when(competenciaDAO.buscarPorId(99)).thenReturn(Optional.empty());
        SolicitudAltaPuestoDTO inexistente = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(99, null, 5.0)),
                null
        );
        assertThrows(RecursoNoEncontradoException.class, () -> gestorPuestos.darDeAltaPuesto(inexistente));

        // Inactiva
        Competencia inactiva = crearCompetencia(3, 103, "COBOL", false);
        when(competenciaDAO.buscarPorCodigo(103)).thenReturn(Optional.of(inactiva));
        SolicitudAltaPuestoDTO compInactiva = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(null, 103, 5.0)),
                null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(compInactiva));

        // Duplicada en el mismo puesto
        Competencia activa = crearCompetencia(1, 101, "JAVA", true);
        when(competenciaDAO.buscarPorId(1)).thenReturn(Optional.of(activa));
        SolicitudAltaPuestoDTO duplicada = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(
                        new CompetenciaPuestoSolicitudDTO(1, null, 6.0),
                        new CompetenciaPuestoSolicitudDTO(1, null, 8.0)
                ),
                null
        );
        assertThrows(ReglaNegocioException.class, () -> gestorPuestos.darDeAltaPuesto(duplicada));
    }

    @Test
    void buscarPuestosYPorCodigoYEmpresas_funcionanCorrectamente() {
        Competencia comp = crearCompetencia(1, 101, "JAVA", true);
        Puesto puesto = new Puesto();
        puesto.setIdPuesto(4);
        puesto.setCodigo(200);
        puesto.setNombre("DEV");
        puesto.setNombreEmpresa("ACME");
        puesto.setDescripcion("DESC");
        puesto.setEstaActivo(true);
        PuestoCompetencia pc = new PuestoCompetencia();
        pc.setCompetencia(comp);
        pc.setPuntajeMinimo(7.0);
        puesto.agregarCompetencia(pc);

        when(puestoDAO.buscarPorFiltros(null, "DEV", "ACME")).thenReturn(List.of(puesto));
        when(puestoDAO.buscarPorCodigo(200)).thenReturn(Optional.of(puesto));
        when(puestoDAO.buscarPorCodigo(999)).thenReturn(Optional.empty());
        when(puestoDAO.buscarEmpresasActivas()).thenReturn(List.of("ACME", "GLOBANT"));

        List<PuestoDTO> filtrados = gestorPuestos.buscarPuestos("  ", " DEV ", "ACME");
        assertEquals(1, filtrados.size());
        assertEquals(200, filtrados.get(0).getCodigo());

        PuestoDTO encontrado = gestorPuestos.buscarPorCodigo(200);
        assertEquals("DEV", encontrado.getNombre());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> gestorPuestos.buscarPorCodigo(999)
        );

        assertEquals(List.of("ACME", "GLOBANT"), gestorPuestos.listarEmpresasActivas());
    }

    private SolicitudAltaPuestoDTO crearSolicitudBase(Integer codigo) {
        return new SolicitudAltaPuestoDTO(
                codigo,
                "Analista QA",
                "Acme",
                "Testing funcional",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0)),
                null
        );
    }

    private Competencia crearCompetencia(Integer id, Integer codigo, String nombre, boolean activa) {
        Competencia c = new Competencia();
        c.setIdCompetencia(id);
        c.setCodigo(codigo);
        c.setNombre(nombre);
        c.setDescripcion("Desc " + nombre);
        c.setEstaActivo(activa);
        return c;
    }
}