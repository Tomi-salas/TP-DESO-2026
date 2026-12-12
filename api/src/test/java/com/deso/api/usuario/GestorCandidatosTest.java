package com.deso.api.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.IRegistroEjecucionProcesoDAO;
import com.deso.api.auditoria.RegistroEjecucionProceso;
import com.deso.api.configuracion.ExcepcionApi;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class GestorCandidatosTest {

    private static final String CABECERA =
            "Nro candidato;Apellido;Nombre;Nro documento;Tipo documento;Fecha nacimiento;Genero;Nacionalidad;Email;Escolaridad;Eliminado\n";

    @Mock
    private IUsuarioDAO usuarioDAO;

    @Mock
    private ICandidatoDAO candidatoDAO;

    @Mock
    private IRegistroEjecucionProcesoDAO registroProcesoDAO;

    @InjectMocks
    private GestorCandidatos gestorCandidatos;

    @Test
    void importarDesdeCsv_archivoNuloOVacio_lanzaBadRequest() {
        ExcepcionApi exNulo = assertThrows(
                ExcepcionApi.class,
                () -> gestorCandidatos.importarDesdeCsv(null)
        );
        assertEquals(HttpStatus.BAD_REQUEST, exNulo.getEstado());

        MockMultipartFile archivoVacio = new MockMultipartFile(
                "archivo", "candidatos.csv", "text/csv", new byte[0]
        );
        ExcepcionApi exVacio = assertThrows(
                ExcepcionApi.class,
                () -> gestorCandidatos.importarDesdeCsv(archivoVacio)
        );
        assertEquals(HttpStatus.BAD_REQUEST, exVacio.getEstado());
    }

    @Test
    void importarDesdeCsv_extensionInvalida_lanzaBadRequest() {
        MockMultipartFile archivoTxt = new MockMultipartFile(
                "archivo", "candidatos.txt", "text/plain",
                "datos".getBytes(StandardCharsets.UTF_8)
        );

        ExcepcionApi ex = assertThrows(
                ExcepcionApi.class,
                () -> gestorCandidatos.importarDesdeCsv(archivoTxt)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getEstado());
    }

    @Test
    void importarDesdeCsv_cabeceraInvalida_lanzaBadRequest() {
        MockMultipartFile archivo = crearCsv("col1;col2;col3\n1;2;3\n");

        ExcepcionApi ex = assertThrows(
                ExcepcionApi.class,
                () -> gestorCandidatos.importarDesdeCsv(archivo)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getEstado());
    }

    @Test
    void importarDesdeCsv_creaActualizaYEliminaYRegistraAuditoria() {
        String contenido = "\uFEFF" + CABECERA
                + "6001;Perez;Juan;30111222;DNI;1995-05-10;M;Argentina;juan@mail.com;Universitario;False\n"
                + "6002;Gomez;Ana;30222333;DNI;15/08/1998;F;Argentina;ana@mail.com;Terciario;false\n"
                + "6003;Lopez;Luis;30333444;DNI;1990-01-20;M;Argentina;luis@mail.com;Secundario;False\n"
                + "   \n"
                + "6004;Diaz;Mara;30444555;DNI;1992-03-12;F;Argentina;mara@mail.com;Universitario;True\n";

        Usuario usuarioExistenteSinCandidato = new Usuario();
        usuarioExistenteSinCandidato.setIdUsuario(20);

        Usuario usuarioDeActualizacion = new Usuario();
        Candidato candidatoExistente = new Candidato(6003);
        candidatoExistente.setEstaActivo(false);
        usuarioDeActualizacion.agregarRol(candidatoExistente);

        Usuario usuarioDeBaja = new Usuario();
        Candidato candidatoAEliminar = new Candidato(6004);
        candidatoAEliminar.setEstaActivo(true);
        usuarioDeBaja.agregarRol(candidatoAEliminar);

        when(candidatoDAO.buscarPorLegajo(6001)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("DNI", "30111222")).thenReturn(Optional.empty());

        when(candidatoDAO.buscarPorLegajo(6002)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("DNI", "30222333")).thenReturn(Optional.of(usuarioExistenteSinCandidato));

        when(candidatoDAO.buscarPorLegajo(6003)).thenReturn(Optional.of(candidatoExistente));
        when(candidatoDAO.buscarPorLegajo(6004)).thenReturn(Optional.of(candidatoAEliminar));

        ResultadoImportacionCandidatosDTO resultado = gestorCandidatos.importarDesdeCsv(crearCsv(contenido));

        assertEquals(4, resultado.getTotalFilas());
        assertEquals(2, resultado.getCreados());
        assertEquals(1, resultado.getActualizados());
        assertEquals(1, resultado.getEliminados());
        assertEquals(0, resultado.getCantidadErrores());
        assertTrue(resultado.getErrores().isEmpty());
        assertTrue(candidatoExistente.getEstaActivo());
        assertFalse(candidatoAEliminar.getEstaActivo());
        assertEquals("LOPEZ", usuarioDeActualizacion.getApellido());

        verify(usuarioDAO).guardar(any(Usuario.class));
        verify(usuarioDAO).modificar(usuarioExistenteSinCandidato);
        verify(usuarioDAO).modificar(usuarioDeActualizacion);
        verify(candidatoDAO).modificar(candidatoExistente);
        verify(candidatoDAO).modificar(candidatoAEliminar);

        ArgumentCaptor<RegistroEjecucionProceso> captor = ArgumentCaptor.forClass(RegistroEjecucionProceso.class);
        verify(registroProcesoDAO).guardar(captor.capture());
        assertEquals("IMPORTACION_CANDIDATOS", captor.getValue().getProceso());
        assertEquals("IMPORTAR_CSV", captor.getValue().getAccion());
    }

    @Test
    void importarDesdeCsv_acumulaErroresDeFilasInvalidas() {
        String contenido = CABECERA
                + "6001;Solo;Tres\n"
                + "-5;Perez;Juan;123;DNI;1995-05-10;M;Arg;a@a.com;Sec;False\n"
                + "6010;Perez;Juan;123;DNI;1995-05-10;M;Arg;a@a.com;Sec;TalVez\n"
                + "6011;Perez;Juan;123;DNI;1995-05-10;M;Arg;a@a.com;Sec;True\n"
                + "6012;;Juan;123;DNI;1995-05-10;M;Arg;a@a.com;Sec;False\n"
                + "6013;Perez;Juan;123;DNI;fecha-invalida;M;Arg;a@a.com;Sec;False\n"
                + "6014;Perez;Juan;123;DNI;1995-05-10;MASC;Arg;a@a.com;Sec;False\n"
                + "6015;Perez;Juan;99888777;DNI;1995-05-10;M;Arg;a@a.com;Sec;False\n";

        Usuario usuarioConOtroCandidato = new Usuario();
        Candidato otroCandidato = new Candidato(9999);
        otroCandidato.setEstaActivo(true);
        usuarioConOtroCandidato.agregarRol(otroCandidato);

        when(candidatoDAO.buscarPorLegajo(6011)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(6012)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(6013)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(6014)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(6015)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("DNI", "99888777")).thenReturn(Optional.of(usuarioConOtroCandidato));

        ResultadoImportacionCandidatosDTO resultado = gestorCandidatos.importarDesdeCsv(crearCsv(contenido));

        assertEquals(8, resultado.getTotalFilas());
        assertEquals(0, resultado.getCreados());
        assertEquals(0, resultado.getActualizados());
        assertEquals(0, resultado.getEliminados());
        assertEquals(8, resultado.getCantidadErrores());
        assertEquals(8, resultado.getErrores().size());

        verify(usuarioDAO, never()).guardar(any());
        verify(registroProcesoDAO).guardar(any(RegistroEjecucionProceso.class));
    }

    @Test
    void buscarCandidatos_normalizaFiltrosYMapeaDtos() {
        Usuario u = new Usuario();
        u.setIdUsuario(7);
        u.setNombre("LUCIA");
        u.setApellido("MARTINEZ");
        u.setTipoDocumento("DNI");
        u.setNroDocumento("40111222");
        u.setFechaNacimiento(LocalDate.of(1999, 4, 1));
        u.setGenero('F');
        u.setNacionalidad("ARGENTINA");
        u.setEmail("lucia@mail.com");
        u.setEscolaridad("UNIVERSITARIO");

        Candidato c = new Candidato(5001);
        c.setIdRol(12);
        c.setEstaActivo(true);
        u.agregarRol(c);

        when(candidatoDAO.buscarPorFiltros("Lucia", null, "5001")).thenReturn(List.of(c));

        List<CandidatoDTO> resultado = gestorCandidatos.buscarCandidatos("  Lucia  ", "   ", " 5001 ");

        assertEquals(1, resultado.size());
        assertEquals(5001, resultado.get(0).getLegajoCandidato());
        assertEquals("LUCIA", resultado.get(0).getNombre());
        assertEquals("MARTINEZ", resultado.get(0).getApellido());
        assertEquals(12, resultado.get(0).getIdRol());
    }

    private MockMultipartFile crearCsv(String contenido) {
        return new MockMultipartFile(
                "archivo",
                "candidatos.csv",
                "text/csv",
                contenido.getBytes(StandardCharsets.UTF_8)
        );
    }
}