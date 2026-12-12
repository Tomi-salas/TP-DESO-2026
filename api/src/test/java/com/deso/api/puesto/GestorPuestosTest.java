package com.deso.api.puesto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.ICompetenciaDAO;
import com.deso.api.configuracion.ExcepcionApi;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class GestorPuestosTest {

    @Mock
    private IPuestoDAO puestoDAO;

    @Mock
    private ICompetenciaDAO competenciaDAO;

    @InjectMocks
    private GestorPuestos gestorPuestos;

    @Test
    void darDeAltaPuesto_exitosoPorIdYPorCodigoCompetencia() {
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
                )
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
    }

    @Test
    void darDeAltaPuesto_validacionesBasicasInvalidas_lanzaBadRequest() {
        SolicitudAltaPuestoDTO codigoInvalido = new SolicitudAltaPuestoDTO(
                0, "Dev", "Empresa", "Desc",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0))
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(codigoInvalido)).getEstado()
        );

        SolicitudAltaPuestoDTO nombreVacio = new SolicitudAltaPuestoDTO(
                501, "   ", "Empresa", "Desc",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0))
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(nombreVacio)).getEstado()
        );

        SolicitudAltaPuestoDTO sinCompetencias = new SolicitudAltaPuestoDTO(
                502, "Dev", "Empresa", "Desc", List.of()
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(sinCompetencias)).getEstado()
        );
    }

    @Test
    void darDeAltaPuesto_codigoDuplicado_lanzaConflict() {
        SolicitudAltaPuestoDTO solicitud = crearSolicitudBase(500);
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.of(new Puesto()));

        ExcepcionApi ex = assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
        assertEquals(HttpStatus.CONFLICT, ex.getEstado());
    }

    @Test
    void darDeAltaPuesto_nombreActivoEnMismaEmpresa_lanzaConflict() {
        SolicitudAltaPuestoDTO solicitud = crearSolicitudBase(500);
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(true);

        ExcepcionApi ex = assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
        assertEquals(HttpStatus.CONFLICT, ex.getEstado());
    }

    @Test
    void darDeAltaPuesto_puntajeFueraDeRango_lanzaBadRequest() {
        SolicitudAltaPuestoDTO solicitud = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 11.0))
        );
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(false);

        ExcepcionApi ex = assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(solicitud));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getEstado());
    }

    @Test
    void darDeAltaPuesto_competenciaInexistenteOInactivaODuplicada_lanzaError() {
        when(puestoDAO.buscarPorCodigo(500)).thenReturn(Optional.empty());
        when(puestoDAO.existeNombreActivoEnEmpresa("ANALISTA QA", "ACME", null)).thenReturn(false);

        // Sin ID ni código
        SolicitudAltaPuestoDTO sinReferencia = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(null, null, 5.0))
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(sinReferencia)).getEstado()
        );

        // Inexistente por ID
        when(competenciaDAO.buscarPorId(99)).thenReturn(Optional.empty());
        SolicitudAltaPuestoDTO inexistente = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(99, null, 5.0))
        );
        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(inexistente)).getEstado()
        );

        // Inactiva
        Competencia inactiva = crearCompetencia(3, 103, "COBOL", false);
        when(competenciaDAO.buscarPorCodigo(103)).thenReturn(Optional.of(inactiva));
        SolicitudAltaPuestoDTO compInactiva = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(new CompetenciaPuestoSolicitudDTO(null, 103, 5.0))
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(compInactiva)).getEstado()
        );

        // Duplicada en el mismo puesto
        Competencia activa = crearCompetencia(1, 101, "JAVA", true);
        when(competenciaDAO.buscarPorId(1)).thenReturn(Optional.of(activa));
        SolicitudAltaPuestoDTO duplicada = new SolicitudAltaPuestoDTO(
                500, "Analista QA", "Acme", "Testing",
                List.of(
                        new CompetenciaPuestoSolicitudDTO(1, null, 6.0),
                        new CompetenciaPuestoSolicitudDTO(1, null, 8.0)
                )
        );
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(ExcepcionApi.class, () -> gestorPuestos.darDeAltaPuesto(duplicada)).getEstado()
        );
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

        ExcepcionApi noEncontrado = assertThrows(
                ExcepcionApi.class,
                () -> gestorPuestos.buscarPorCodigo(999)
        );
        assertEquals(HttpStatus.NOT_FOUND, noEncontrado.getEstado());

        assertEquals(List.of("ACME", "GLOBANT"), gestorPuestos.listarEmpresasActivas());
    }

    private SolicitudAltaPuestoDTO crearSolicitudBase(Integer codigo) {
        return new SolicitudAltaPuestoDTO(
                codigo,
                "Analista QA",
                "Acme",
                "Testing funcional",
                List.of(new CompetenciaPuestoSolicitudDTO(1, null, 7.0))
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