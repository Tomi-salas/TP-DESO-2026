package com.deso.api.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.usuario.dto.CandidatoDTO;
import com.deso.api.usuario.dto.ResultadoImportacionCandidatosDTO;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

@ExtendWith(MockitoExtension.class)
class GestorCandidatosTest {

    private static final String CABECERA =
            "NroCandidato;Apellido;Nombre;NroDoc;TipoDoc;FechaNac;Genero;Nacionalidad;Email;Escolaridad;Eliminado\n";

    @Mock
    private IUsuarioDAO usuarioDAO;

    @Mock
    private ICandidatoDAO candidatoDAO;

    @Mock
    private GestorDeAuditoria gestorDeAuditoria;

    @InjectMocks
    private GestorCandidatos gestorCandidatos;

    @Test
    void importarDesdeCsv_archivoInvalido_lanzaReglaNegocio() {
        assertThrows(ReglaNegocioException.class, () -> gestorCandidatos.importarDesdeCsv(null));

        MockMultipartFile vacio = new MockMultipartFile("archivo", "vacio.csv", "text/csv", new byte[0]);
        assertThrows(ReglaNegocioException.class, () -> gestorCandidatos.importarDesdeCsv(vacio));

        MockMultipartFile noCsv = new MockMultipartFile(
                "archivo", "datos.txt", "text/plain", "a;b".getBytes(StandardCharsets.UTF_8));
        assertThrows(ReglaNegocioException.class, () -> gestorCandidatos.importarDesdeCsv(noCsv));

        MockMultipartFile cabeceraMala = crearCsv("Col1;Col2;Col3\n1;A;B\n");
        assertThrows(ReglaNegocioException.class, () -> gestorCandidatos.importarDesdeCsv(cabeceraMala));
    }

    @Test
    void importarDesdeCsv_altaModificacionBajaYSinCambiosConAuditoria() {
        when(candidatoDAO.buscarPorLegajo(5001)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("DNI", "40111222")).thenReturn(Optional.empty());

        Usuario uIdentico = crearUsuario(12, "FERNANDEZ", "LUCIA", "DNI", "40222333",
                LocalDate.of(1998, 5, 10), 'M', "ARGENTINA", "lucia@mail.com", "UNIVERSITARIO");
        Candidato cIdentico = crearCandidato(22, 5002, true);
        uIdentico.agregarRol(cIdentico);
        when(candidatoDAO.buscarPorLegajo(5002)).thenReturn(Optional.of(cIdentico));

        Usuario uMod = crearUsuario(13, "GOMEZ", "CARLOS", "DNI", "40333444",
                LocalDate.of(1995, 3, 20), 'H', "ARGENTINA", "viejo@mail.com", "SECUNDARIO");
        Candidato cMod = crearCandidato(23, 5003, true);
        uMod.agregarRol(cMod);
        when(candidatoDAO.buscarPorLegajo(5003)).thenReturn(Optional.of(cMod));

        Usuario uBaja = crearUsuario(14, "LOPEZ", "MARIA", "DNI", "40444555", null, 'M', null, null, null);
        Candidato cBaja = crearCandidato(24, 5004, true);
        uBaja.agregarRol(cBaja);
        when(candidatoDAO.buscarPorLegajo(5004)).thenReturn(Optional.of(cBaja));

        when(candidatoDAO.buscarPorLegajo(5005)).thenReturn(Optional.empty());

        Candidato cInactivo = crearCandidato(26, 5006, false);
        when(candidatoDAO.buscarPorLegajo(5006)).thenReturn(Optional.of(cInactivo));

        String contenido = "\uFEFF" + CABECERA
                + "5001;Perez;Juan;40111222;DNI;15/08/1999;H;Argentina;juan@mail.com;Universitario;False\n"
                + "5002;Fernandez;Lucia;40222333;DNI;1998-05-10;M;Argentina;lucia@mail.com;Universitario;False\n"
                + "5003;Gomez;Carlos;40333444;DNI;20/03/1995;H;Argentina;nuevo@mail.com;Secundario;False\n"
                + "5004;Lopez;Maria;40444555;DNI;;M;;;;True\n"
                + "5005;Inexistente;Nadie;40555666;DNI;;;;;;True\n"
                + "5006;YaBaja;Nadie;40666777;DNI;;;;;;True\n";

        ResultadoImportacionCandidatosDTO res = gestorCandidatos.importarDesdeCsv(crearCsv(contenido), 2);

        assertEquals(6, res.getTotalFilas());
        assertEquals(1, res.getCreados());
        assertEquals(1, res.getActualizados());
        assertEquals(1, res.getEliminados());
        assertEquals(3, res.getSinCambios());
        assertEquals(0, res.getCantidadErrores());
        assertFalse(cBaja.getEstaActivo());

        verify(usuarioDAO).guardar(any(Usuario.class));
        verify(usuarioDAO).modificar(uMod);
        verify(candidatoDAO).modificar(cMod);
        verify(candidatoDAO).modificar(cBaja);
        verify(candidatoDAO, never()).modificar(cIdentico);
        verify(candidatoDAO, never()).modificar(cInactivo);

        verify(gestorDeAuditoria).registrar(2, "ALTA", "Candidato", 5001);
        verify(gestorDeAuditoria).registrar(2, "MODIFICACION", "Candidato", 23);
        verify(gestorDeAuditoria).registrar(2, "BAJA", "Candidato", 24);
    }

    @Test
    void importarDesdeCsv_erroresDeCatalogoColisionesYDuplicadosSinAbortarLote() {
        when(candidatoDAO.buscarPorLegajo(7001)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(7002)).thenReturn(Optional.empty());
        when(candidatoDAO.buscarPorLegajo(7003)).thenReturn(Optional.empty());

        Usuario uExistente = crearUsuario(30, "RUIZ", "ANA", "DNI", "41000001", null, 'M', null, null, null);
        Candidato cExistente = crearCandidato(31, 6001, true);
        uExistente.agregarRol(cExistente);
        Usuario otroUsuario = crearUsuario(99, "OTRO", "USER", "DNI", "41999999", null, 'H', null, null, null);
        when(candidatoDAO.buscarPorLegajo(6001)).thenReturn(Optional.of(cExistente));
        when(usuarioDAO.buscarPorDocumento("DNI", "41999999")).thenReturn(Optional.of(otroUsuario));

        Usuario uConCandidatoInactivo = crearUsuario(40, "SOSA", "PEDRO", "PP", "AB999", null, 'H', null, null, null);
        uConCandidatoInactivo.agregarRol(crearCandidato(41, 6099, false));
        when(candidatoDAO.buscarPorLegajo(6002)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("PP", "AB999")).thenReturn(Optional.of(uConCandidatoInactivo));

        when(candidatoDAO.buscarPorLegajo(6003)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("LC", "22333444")).thenReturn(Optional.empty());

        when(candidatoDAO.buscarPorLegajo(6004)).thenReturn(Optional.empty());

        String contenido = CABECERA
                + "7001;A;B;111;PASAPORTE;;H;;;;False\n"
                + "7002;A;B;112;DNI;;F;;;;False\n"
                + "7003;A;B;113;DNI;99/99/2020;H;;;;False\n"
                + "6001;Ruiz;Ana;41999999;DNI;;M;;;;False\n"
                + "6002;Sosa;Pedro;ab999;PP;;H;;;;False\n"
                + "6003;Diaz;Sol;22333444;LC;1997-01-10;M;Argentina;sol@mail.com;Terciario;False\n"
                + "6003;Diaz;Sol;99999999;DNI;;M;;;;False\n"
                + "6004;Otro;Nombre;22333444;LC;;H;;;;False\n";

        ResultadoImportacionCandidatosDTO res = gestorCandidatos.importarDesdeCsv(crearCsv(contenido));

        assertEquals(8, res.getTotalFilas());
        assertEquals(1, res.getCreados());
        assertEquals(0, res.getActualizados());
        assertEquals(0, res.getEliminados());
        assertEquals(0, res.getSinCambios());
        assertEquals(7, res.getCantidadErrores());
        assertEquals(7, res.getErrores().size());
        verify(gestorDeAuditoria).registrar(eq(null), eq("ALTA"), eq("Candidato"), eq(6003));
    }

    @Test
    void importarDesdeCsv_usuarioExistenteSinRolCandidato_asociaRolYAuditaAlta() {
        Usuario usuarioConsultor = crearUsuario(50, "SALAS", "TOMAS", "DNI", "42100200", null, 'H', null, null, null);
        when(candidatoDAO.buscarPorLegajo(8001)).thenReturn(Optional.empty());
        when(usuarioDAO.buscarPorDocumento("DNI", "42100200")).thenReturn(Optional.of(usuarioConsultor));

        String contenido = CABECERA
                + "8001;Salas;Tomas;42100200;DNI;;H;Argentina;tomas@mail.com;Universitario;False\n";

        ResultadoImportacionCandidatosDTO res = gestorCandidatos.importarDesdeCsv(crearCsv(contenido), 1);

        assertEquals(1, res.getCreados());
        assertEquals(0, res.getCantidadErrores());
        assertTrue(usuarioConsultor.obtenerRolCandidatoActivo().isPresent());
        verify(usuarioDAO).modificar(usuarioConsultor);
        verify(gestorDeAuditoria).registrar(1, "ALTA", "Candidato", 8001);
    }

    @Test
    void buscarCandidatos_normalizaFiltrosYMapeaDto() {
        Usuario u = crearUsuario(5, "PEREZ", "JUAN", "DNI", "40111222",
                LocalDate.of(1999, 8, 15), 'H', "ARGENTINA", "juan@mail.com", "UNIVERSITARIO");
        Candidato c = crearCandidato(9, 5001, true);
        u.agregarRol(c);

        when(candidatoDAO.buscarPorFiltros("JUAN", "PEREZ", null)).thenReturn(List.of(c));

        List<CandidatoDTO> resultado = gestorCandidatos.buscarCandidatos(" JUAN ", " PEREZ ", "   ");

        assertEquals(1, resultado.size());
        assertEquals(5001, resultado.get(0).getLegajoCandidato());
        assertEquals("PEREZ", resultado.get(0).getApellido());
        assertEquals("DNI", resultado.get(0).getTipoDocumento());
    }

    private MockMultipartFile crearCsv(String contenido) {
        return new MockMultipartFile(
                "archivo", "candidatos.csv", "text/csv", contenido.getBytes(StandardCharsets.UTF_8));
    }

    private Usuario crearUsuario(
            Integer id,
            String apellido,
            String nombre,
            String tipoDoc,
            String nroDoc,
            LocalDate fechaNac,
            Character genero,
            String nacionalidad,
            String email,
            String escolaridad) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setApellido(apellido);
        u.setNombre(nombre);
        u.setTipoDocumento(tipoDoc);
        u.setNroDocumento(nroDoc);
        u.setFechaNacimiento(fechaNac);
        u.setGenero(genero);
        u.setNacionalidad(nacionalidad);
        u.setEmail(email);
        u.setEscolaridad(escolaridad);
        return u;
    }

    private Candidato crearCandidato(Integer idRol, Integer legajo, boolean activo) {
        Candidato c = new Candidato(legajo);
        c.setIdRol(idRol);
        c.setEstaActivo(activo);
        return c;
    }
}