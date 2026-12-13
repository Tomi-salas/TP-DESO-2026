package com.deso.api.evaluacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.TipoCompetencia;
import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.configuracion.ConfiguracionSistema;
import com.deso.api.configuracion.IConfiguracionDAO;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.evaluacion.dto.CandidatoParaEvaluarDTO;
import com.deso.api.evaluacion.dto.ClavesCandidatoDTO;
import com.deso.api.evaluacion.dto.EvaluacionCreadaDTO;
import com.deso.api.evaluacion.dto.GenerarEvaluacionRequestDTO;
import com.deso.api.evaluacion.dto.PuestoEvaluacionDTO;
import com.deso.api.evaluacion.exportacion.AdaptadorExcel;
import com.deso.api.excepciones.ConflictoNegocioException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.IFactorDAO;
import com.deso.api.pregunta.IPreguntaDAO;
import com.deso.api.pregunta.Pregunta;
import com.deso.api.puesto.IPuestoDAO;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.ICandidatoDAO;
import com.deso.api.usuario.Usuario;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorDeEvaluacionesTest {

    @Mock
    private ICandidatoDAO candidatoDAO;
    @Mock
    private IPuestoDAO puestoDAO;
    @Mock
    private IFactorDAO factorDAO;
    @Mock
    private IPreguntaDAO preguntaDAO;
    @Mock
    private IEvaluacionDAO evaluacionDAO;
    @Mock
    private ICuestionarioDAO cuestionarioDAO;
    @Mock
    private IConfiguracionDAO configuracionDAO;
    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    private AdaptadorExcel adaptadorExcel;
    private GestorDeEvaluaciones gestor;

    @BeforeEach
    void setUp() {
        adaptadorExcel = new AdaptadorExcel();
        gestor = new GestorDeEvaluaciones(
                candidatoDAO,
                puestoDAO,
                factorDAO,
                preguntaDAO,
                evaluacionDAO,
                cuestionarioDAO,
                configuracionDAO,
                gestorDeAuditoria,
                adaptadorExcel);
    }

    @Test
    void buscarCandidatosYObtenerPuestos_debeMapearCorrectamente() {
        Candidato cand = crearCandidato(5001, "JUAN", "PEREZ", "40111222", true);
        when(candidatoDAO.buscarPorFiltros("JU", "", "")).thenReturn(List.of(cand));

        List<CandidatoParaEvaluarDTO> candidatos = gestor.buscarCandidatosParaEvaluar("JU", "", "");
        assertEquals(1, candidatos.size());
        assertEquals(5001, candidatos.getFirst().getLegajo());
        assertEquals("PEREZ", candidatos.getFirst().getApellido());

        Puesto puesto = crearPuestoConCompetencia(301, "JAVA DEV", true, 101, "BACKEND JAVA", 3.5);
        when(puestoDAO.buscarPorFiltros("", "", "")).thenReturn(List.of(puesto));
        when(puestoDAO.buscarPorCodigo(301)).thenReturn(Optional.of(puesto));

        List<PuestoEvaluacionDTO> puestos = gestor.obtenerPuestos();
        assertEquals(1, puestos.size());
        assertEquals(1, puestos.getFirst().getCompetencias().size());

        PuestoEvaluacionDTO detalle = gestor.seleccionarPuesto(301);
        assertEquals("JAVA DEV", detalle.getNombre());
        assertThrows(ReglaNegocioException.class, () -> gestor.seleccionarPuesto(null));
    }

    @Test
    void verificarCuestionariosActivos_debeValidarListaVaciaYDetectarActivos() {
        assertThrows(ReglaNegocioException.class, () -> gestor.verificarCuestionariosActivos(null));
        assertThrows(ReglaNegocioException.class, () -> gestor.verificarCuestionariosActivos(List.of()));

        Candidato libre = crearCandidato(5001, "JUAN", "PEREZ", "40111222", true);
        Candidato ocupado = crearCandidato(5003, "MARTIN", "GOMEZ", "40333444", true);
        when(candidatoDAO.buscarPorLegajo(5001)).thenReturn(Optional.of(libre));
        when(candidatoDAO.buscarPorLegajo(5003)).thenReturn(Optional.of(ocupado));
        when(cuestionarioDAO.buscarActivoPorCandidato(5001)).thenReturn(Optional.empty());
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(new Cuestionario()));

        List<CandidatoParaEvaluarDTO> bloqueados =
                gestor.verificarCuestionariosActivos(List.of(5001, 5003));
        assertEquals(1, bloqueados.size());
        assertEquals(5003, bloqueados.getFirst().getLegajo());
    }

    @Test
    void verificarCompetenciasEvaluables_debeRespetarDecision6() {
        Puesto puesto = crearPuestoConCompetencia(302, "DEVOPS", true, 103, "ARQUITECTURA CLOUD", 4.0);
        when(puestoDAO.buscarPorCodigo(302)).thenReturn(Optional.of(puesto));

        Factor f1 = new Factor();
        f1.setCodigo(204);
        f1.setEstaActivo(true);
        when(factorDAO.buscarPorCompetencia(103)).thenReturn(List.of(f1));
        when(preguntaDAO.buscarPorFactor(204)).thenReturn(List.of(new Pregunta()));

        List<CompetenciaDTO> noEvaluables = gestor.verificarCompetenciasEvaluables(302);
        assertEquals(1, noEvaluables.size());
        assertEquals("ARQUITECTURA CLOUD", noEvaluables.getFirst().getNombre());

        // Si al menos un factor tiene >= 2 preguntas, pasa a ser evaluable
        when(preguntaDAO.buscarPorFactor(204)).thenReturn(List.of(new Pregunta(), new Pregunta()));
        assertTrue(gestor.verificarCompetenciasEvaluables(302).isEmpty());
    }

    @Test
    void generarClavesYGenerarEvaluacion_debenPersistirYAuditarCorrectamente() {
        Candidato c1 = crearCandidato(5001, "JUAN", "PEREZ", "40111222", true);
        Candidato c2 = crearCandidato(5002, "LUCIA", "FERNANDEZ", "40222333", true);
        when(candidatoDAO.buscarPorLegajo(5001)).thenReturn(Optional.of(c1));
        when(candidatoDAO.buscarPorLegajo(5002)).thenReturn(Optional.of(c2));
        when(cuestionarioDAO.buscarActivoPorCandidato(5001)).thenReturn(Optional.empty());
        when(cuestionarioDAO.buscarActivoPorCandidato(5002)).thenReturn(Optional.empty());
        when(cuestionarioDAO.existsByClaveAcceso(anyString())).thenReturn(true, false, false);

        List<ClavesCandidatoDTO> claves = gestor.generarClaves(List.of(5001, 5002));
        assertEquals(2, claves.size());
        assertTrue(claves.get(0).getClaveAcceso().matches("^[A-Z0-9]{8}$"));
        assertFalse(claves.get(0).getClaveAcceso().equals(claves.get(1).getClaveAcceso()));

        Puesto puesto = crearPuestoConCompetencia(301, "JAVA DEV", true, 101, "BACKEND JAVA", 3.5);
        when(puestoDAO.buscarPorCodigo(301)).thenReturn(Optional.of(puesto));
        Factor f1 = new Factor();
        f1.setCodigo(201);
        f1.setEstaActivo(true);
        when(factorDAO.buscarPorCompetencia(101)).thenReturn(List.of(f1));
        when(preguntaDAO.buscarPorFactor(201)).thenReturn(List.of(new Pregunta(), new Pregunta()));

        ConfiguracionSistema cfg = new ConfiguracionSistema(1, 30, 3, 72, 4, "INSTRUCCIONES");
        when(configuracionDAO.obtener()).thenReturn(Optional.of(cfg));

        Evaluacion previa = new Evaluacion();
        previa.setNroEvaluacion(2);
        when(evaluacionDAO.buscarPorPuesto(301)).thenReturn(List.of(previa));
        when(evaluacionDAO.guardar(any(Evaluacion.class))).thenAnswer(inv -> {
            Evaluacion ev = inv.getArgument(0);
            ev.setIdEvaluacion(99);
            return ev;
        });

        GenerarEvaluacionRequestDTO req = GenerarEvaluacionRequestDTO.builder()
                .codigoPuesto(301)
                .idUsuario(2)
                .claves(claves)
                .build();

        EvaluacionCreadaDTO creada = gestor.generarEvaluacion(req);
        assertEquals(99, creada.getIdEvaluacion());
        assertEquals(3, creada.getNroEvaluacion());
        assertEquals(2, creada.getCantidadCuestionarios());
        verify(gestorDeAuditoria).registrar(eq(2), eq("ALTA"), eq("Evaluacion"), eq(99));
    }

    @Test
    void validacionesDeErrorEnGenerarEvaluacionYClaves() {
        assertThrows(ReglaNegocioException.class, () -> gestor.generarEvaluacion(null));
        assertThrows(
                ReglaNegocioException.class,
                () -> gestor.generarEvaluacion(GenerarEvaluacionRequestDTO.builder().codigoPuesto(301).build()));

        Candidato bloqueado = crearCandidato(5003, "MARTIN", "GOMEZ", "40333444", true);
        when(candidatoDAO.buscarPorLegajo(5003)).thenReturn(Optional.of(bloqueado));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(new Cuestionario()));
        assertThrows(ConflictoNegocioException.class, () -> gestor.generarClaves(List.of(5003)));

        Candidato inactivo = crearCandidato(5009, "ANA", "PAZ", "40999999", false);
        when(candidatoDAO.buscarPorLegajo(5009)).thenReturn(Optional.of(inactivo));
        assertThrows(ReglaNegocioException.class, () -> gestor.verificarCuestionariosActivos(List.of(5009)));

        when(puestoDAO.buscarPorCodigo(404)).thenReturn(Optional.empty());
        assertThrows(RecursoNoEncontradoException.class, () -> gestor.seleccionarPuesto(404));

        Puesto puestoInactivo = crearPuestoConCompetencia(305, "BAJA", false, 101, "JAVA", 3.0);
        when(puestoDAO.buscarPorCodigo(305)).thenReturn(Optional.of(puestoInactivo));
        assertThrows(ReglaNegocioException.class, () -> gestor.seleccionarPuesto(305));

        Puesto puestoNoEvaluable = crearPuestoConCompetencia(302, "DEVOPS", true, 103, "CLOUD", 4.0);
        when(puestoDAO.buscarPorCodigo(302)).thenReturn(Optional.of(puestoNoEvaluable));
        when(factorDAO.buscarPorCompetencia(103)).thenReturn(List.of());

        GenerarEvaluacionRequestDTO reqNoEval = GenerarEvaluacionRequestDTO.builder()
                .codigoPuesto(302)
                .claves(List.of(ClavesCandidatoDTO.builder()
                        .apellido("PEREZ").nombre("JUAN").tipoDocumento("DNI")
                        .nroDocumento("40111222").nroCandidato(5001).claveAcceso("ABCD1234").build()))
                .build();
        assertThrows(ReglaNegocioException.class, () -> gestor.generarEvaluacion(reqNoEval));
        verify(evaluacionDAO, never()).guardar(any());
    }

    @Test
    void adaptadorExcel_debeGenerarArchivoXlsValidoEnMemoriaYEnDisco(@TempDir Path tempDir) throws Exception {
        List<ClavesCandidatoDTO> datos = List.of(
                ClavesCandidatoDTO.builder()
                        .apellido("PEREZ")
                        .nombre("JUAN")
                        .tipoDocumento("DNI")
                        .nroDocumento("40111222")
                        .nroCandidato(5001)
                        .claveAcceso("ABCD1234")
                        .build());

        byte[] bytes = gestor.exportarListaCandidatosConClaves(datos);
        assertNotNull(bytes);
        assertTrue(bytes.length > 0);

        try (HSSFWorkbook wb = new HSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals("Candidatos y Claves", wb.getSheetAt(0).getSheetName());
            assertEquals("PEREZ", wb.getSheetAt(0).getRow(1).getCell(0).getStringCellValue());
            assertEquals("ABCD1234", wb.getSheetAt(0).getRow(1).getCell(5).getStringCellValue());
        }

        Path archivo = tempDir.resolve(gestor.construirNombreArchivoExcel("DESARROLLADOR JAVA SSR"));
        gestor.exportarListaCandidatosConClaves(datos, archivo.toString());
        assertTrue(Files.exists(archivo));
        assertTrue(Files.size(archivo) > 0);

        assertThrows(ReglaNegocioException.class, () -> adaptadorExcel.exportarListaCandidatos(List.of()));
        assertThrows(ReglaNegocioException.class, () -> adaptadorExcel.exportarListaCandidatos(datos, "  "));
    }

    private Candidato crearCandidato(
            int legajo, String nombre, String apellido, String dni, boolean activo) {
        Usuario u = new Usuario();
        u.setIdUsuario(legajo);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setTipoDocumento("DNI");
        u.setNroDocumento(dni);
        u.setEmail(nombre.toLowerCase() + "@mail.com");

        Candidato c = new Candidato();
        c.setIdRol(legajo);
        c.setLegajoCandidato(legajo);
        c.setEstaActivo(activo);
        c.setUsuario(u);
        return c;
    }

    private Puesto crearPuestoConCompetencia(
            int codigoPuesto,
            String nombrePuesto,
            boolean puestoActivo,
            int codComp,
            String nombreComp,
            double puntajeMin) {
        Competencia comp = new Competencia();
        comp.setIdCompetencia(codComp);
        comp.setCodigo(codComp);
        comp.setNombre(nombreComp);
        comp.setDescripcion("DESC");
        comp.setTipo(TipoCompetencia.TECNICA);
        comp.setEstaActivo(true);

        Puesto puesto = new Puesto();
        puesto.setIdPuesto(1);
        puesto.setCodigo(codigoPuesto);
        puesto.setNombre(nombrePuesto);
        puesto.setNombreEmpresa("TECH SA");
        puesto.setDescripcion("DESC PUESTO");
        puesto.setEstaActivo(puestoActivo);

        PuestoCompetencia pc = new PuestoCompetencia(1, puesto, comp, puntajeMin);
        puesto.agregarCompetencia(pc);
        return puesto;
    }
}
