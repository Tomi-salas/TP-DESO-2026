package com.deso.api.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.usuario.adapter.IAdaptadorLDAP;
import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;
import com.deso.api.usuario.dto.SolicitudIngresoCandidatoDTO;
import com.deso.api.usuario.dto.SolicitudIngresoConsultorDTO;
import com.deso.api.usuario.strategy.EstrategiaAutenticacion;
import com.deso.api.usuario.strategy.EstrategiaAutenticacionCandidato;
import com.deso.api.usuario.strategy.EstrategiaAutenticacionConsultor;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GestorAutenticacionTest {

    @Mock
    private IUsuarioDAO usuarioDAO;

    @Mock
    private ICandidatoDAO candidatoDAO;

    @Mock
    private ICuestionarioDAO cuestionarioDAO;

    @Mock
    private IAdaptadorLDAP adaptadorLDAP;

    private GestorAutenticacion gestorAutenticacion;

    @BeforeEach
    void setUp() {
        EstrategiaAutenticacion estrategiaConsultor =
                new EstrategiaAutenticacionConsultor(usuarioDAO, adaptadorLDAP);
        EstrategiaAutenticacion estrategiaCandidato =
                new EstrategiaAutenticacionCandidato(candidatoDAO, cuestionarioDAO);

        gestorAutenticacion = new GestorAutenticacion(
                List.of(estrategiaConsultor, estrategiaCandidato),
                usuarioDAO,
                cuestionarioDAO
        );
    }

    @Test
    void autenticarConsultor_exitoso() {
        Usuario usuario = crearUsuarioBase(2, "ADMIN", "TOMAS", "SALAS", "DNI", "42100200");
        Consultor consultor = crearConsultor(1, 1001, true);
        usuario.agregarRol(consultor);

        SolicitudIngresoConsultorDTO solicitud = new SolicitudIngresoConsultorDTO();
        solicitud.setNombreUsuario("  admin  ");
        solicitud.setContrasena("admin123");

        when(usuarioDAO.buscarPorNombreUsuario("ADMIN")).thenReturn(Optional.of(usuario));
        when(adaptadorLDAP.autenticar("ADMIN", "admin123")).thenReturn(true);

        RespuestaAutenticacionDTO respuesta = gestorAutenticacion.autenticarConsultor(solicitud);

        assertEquals(2, respuesta.getIdUsuario());
        assertEquals(1, respuesta.getIdRol());
        assertEquals("CONSULTOR", respuesta.getRol());
        assertEquals("ADMIN", respuesta.getNombreUsuario());
        assertEquals(1001, respuesta.getLegajo());
        assertNull(respuesta.getIdCuestionario());
    }

    @Test
    void autenticarConsultor_erroresDeValidacionYCredenciales() {
        SolicitudIngresoConsultorDTO solicitud = new SolicitudIngresoConsultorDTO();
        solicitud.setNombreUsuario("admin");
        solicitud.setContrasena("mala");

        // Usuario inexistente
        when(usuarioDAO.buscarPorNombreUsuario("ADMIN")).thenReturn(Optional.empty());
        AutenticacionFallidaException exInexistente = assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarConsultor(solicitud)
        );
        assertEquals("El usuario o la contraseña no son válidos", exInexistente.getMessage());

        // Usuario sin rol consultor activo
        Usuario sinRolActivo = crearUsuarioBase(2, "ADMIN", "TOMAS", "SALAS", "DNI", "42100200");
        sinRolActivo.agregarRol(crearConsultor(1, 1001, false));
        when(usuarioDAO.buscarPorNombreUsuario("ADMIN")).thenReturn(Optional.of(sinRolActivo));
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarConsultor(solicitud)
        );

        // Contraseña rechazada por LDAP
        Usuario conRolActivo = crearUsuarioBase(2, "ADMIN", "TOMAS", "SALAS", "DNI", "42100200");
        conRolActivo.agregarRol(crearConsultor(1, 1001, true));
        when(usuarioDAO.buscarPorNombreUsuario("ADMIN")).thenReturn(Optional.of(conRolActivo));
        when(adaptadorLDAP.autenticar("ADMIN", "mala")).thenReturn(false);
        AutenticacionFallidaException exLdap = assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarConsultor(solicitud)
        );
        assertEquals("El usuario o la contraseña no son válidos", exLdap.getMessage());
    }

    @Test
    void autenticarCandidato_exitosoConNormalizacionDeDocumento() {
        Usuario usuario = crearUsuarioBase(5, null, "LUCIA", "PEREZ", "PP", "AB123456");
        Candidato candidato = crearCandidato(9, 5003, true);
        usuario.agregarRol(candidato);

        Cuestionario cuestionario = new Cuestionario();
        cuestionario.setIdCuestionario(5);
        cuestionario.setClaveAcceso("AbCd1234");
        cuestionario.setCantidadAccesos(1);
        cuestionario.setAccesosPermitidos(3);

        SolicitudIngresoCandidatoDTO solicitud = new SolicitudIngresoCandidatoDTO();
        solicitud.setTipoDocumento(" pp ");
        solicitud.setNroDocumento(" ab123456 ");
        solicitud.setClaveAcceso(" AbCd1234 ");

        when(candidatoDAO.buscarActivoPorDocumento("PP", "AB123456")).thenReturn(Optional.of(candidato));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(cuestionario));

        RespuestaAutenticacionDTO respuesta = gestorAutenticacion.autenticarCandidato(solicitud);

        assertEquals(5, respuesta.getIdUsuario());
        assertEquals(9, respuesta.getIdRol());
        assertEquals("CANDIDATO", respuesta.getRol());
        assertEquals(5003, respuesta.getLegajo());
        assertEquals(5, respuesta.getIdCuestionario());
    }

    @Test
    void autenticarCandidato_erroresDeCuestionarioClaveYTransicionAIncompletoPorAccesos() {
        Usuario usuario = crearUsuarioBase(5, null, "LUCIA", "PEREZ", "DNI", "40333444");
        Candidato candidato = crearCandidato(9, 5003, true);
        usuario.agregarRol(candidato);

        SolicitudIngresoCandidatoDTO solicitud = new SolicitudIngresoCandidatoDTO();
        solicitud.setTipoDocumento("DNI");
        solicitud.setNroDocumento("40333444");
        solicitud.setClaveAcceso("ABCD1234");

        // Candidato no encontrado
        when(candidatoDAO.buscarActivoPorDocumento("DNI", "40333444")).thenReturn(Optional.empty());
        AutenticacionFallidaException exNoEncontrado = assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarCandidato(solicitud)
        );
        assertEquals(
                "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato",
                exNoEncontrado.getMessage()
        );

        // Sin cuestionario activo
        when(candidatoDAO.buscarActivoPorDocumento("DNI", "40333444")).thenReturn(Optional.of(candidato));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.empty());
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarCandidato(solicitud)
        );

        // Clave incorrecta
        Cuestionario cuestionarioClaveDistinta = new Cuestionario();
        cuestionarioClaveDistinta.setIdCuestionario(5);
        cuestionarioClaveDistinta.setClaveAcceso("OTRA9999");
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(cuestionarioClaveDistinta));
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarCandidato(solicitud)
        );

        // Máximo de accesos alcanzado -> transiciona a INCOMPLETO y persiste
        Cuestionario cuestionarioAgotado = new Cuestionario();
        cuestionarioAgotado.setIdCuestionario(5);
        cuestionarioAgotado.setClaveAcceso("ABCD1234");
        cuestionarioAgotado.setEstado(EstadoCuestionario.EN_PROCESO);
        cuestionarioAgotado.setCantidadAccesos(3);
        cuestionarioAgotado.setAccesosPermitidos(3);
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(cuestionarioAgotado));

        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticarCandidato(solicitud)
        );
        assertEquals(EstadoCuestionario.INCOMPLETO, cuestionarioAgotado.getEstado());
        assertNotNull(cuestionarioAgotado.getFechaHoraCambioEstado());
        verify(cuestionarioDAO).modificar(cuestionarioAgotado);
    }

    @Test
    void autenticar_tipoNoSoportadoOCredencialesCruzadas_lanzaError() {
        SolicitudIngresoConsultorDTO credConsultor = new SolicitudIngresoConsultorDTO("ADMIN", "admin123");
        SolicitudIngresoCandidatoDTO credCandidato = new SolicitudIngresoCandidatoDTO("DNI", "40333444", "ABCD1234");

        assertThrows(
                ReglaNegocioException.class,
                () -> gestorAutenticacion.autenticar(null, credConsultor)
        );
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticar(TipoDeLogueo.CONSULTOR, credCandidato)
        );
        assertThrows(
                AutenticacionFallidaException.class,
                () -> gestorAutenticacion.autenticar(TipoDeLogueo.CANDIDATO, credConsultor)
        );
    }

    @Test
    void obtenerUsuarioPorId_consultorCandidatoYErrores() {
        // Usuario inexistente
        when(usuarioDAO.buscarPorId(99)).thenReturn(Optional.empty());
        assertThrows(
                RecursoNoEncontradoException.class,
                () -> gestorAutenticacion.obtenerUsuarioPorId(99)
        );

        // Usuario consultor activo
        Usuario usuarioConsultor = crearUsuarioBase(2, "ADMIN", "TOMAS", "SALAS", "DNI", "42100200");
        usuarioConsultor.agregarRol(crearConsultor(1, 1001, true));
        when(usuarioDAO.buscarPorId(2)).thenReturn(Optional.of(usuarioConsultor));
        RespuestaAutenticacionDTO respConsultor = gestorAutenticacion.obtenerUsuarioPorId(2);
        assertEquals("CONSULTOR", respConsultor.getRol());
        assertEquals(1001, respConsultor.getLegajo());

        // Usuario candidato activo con cuestionario activo
        Usuario usuarioCandidato = crearUsuarioBase(5, null, "LUCIA", "PEREZ", "DNI", "40333444");
        usuarioCandidato.agregarRol(crearCandidato(9, 5003, true));
        Cuestionario cuestionario = new Cuestionario();
        cuestionario.setIdCuestionario(12);
        when(usuarioDAO.buscarPorId(5)).thenReturn(Optional.of(usuarioCandidato));
        when(cuestionarioDAO.buscarActivoPorCandidato(5003)).thenReturn(Optional.of(cuestionario));
        RespuestaAutenticacionDTO respCandidato = gestorAutenticacion.obtenerUsuarioPorId(5);
        assertEquals("CANDIDATO", respCandidato.getRol());
        assertEquals(12, respCandidato.getIdCuestionario());

        // Usuario sin rol activo
        Usuario sinRoles = crearUsuarioBase(8, "INACTIVO", "JUAN", "DIAZ", "DNI", "30111222");
        when(usuarioDAO.buscarPorId(8)).thenReturn(Optional.of(sinRoles));
        assertThrows(
                ReglaNegocioException.class,
                () -> gestorAutenticacion.obtenerUsuarioPorId(8)
        );
    }

    private Usuario crearUsuarioBase(
            Integer id, String nombreUsuario, String nombre, String apellido, String tipoDoc, String nroDoc) {
        Usuario u = new Usuario();
        u.setIdUsuario(id);
        u.setNombreUsuario(nombreUsuario);
        u.setNombre(nombre);
        u.setApellido(apellido);
        u.setTipoDocumento(tipoDoc);
        u.setNroDocumento(nroDoc);
        return u;
    }

    private Consultor crearConsultor(Integer idRol, Integer legajo, boolean activo) {
        Consultor c = new Consultor();
        c.setIdRol(idRol);
        c.setLegajoConsultor(legajo);
        c.setEstaActivo(activo);
        return c;
    }

    private Candidato crearCandidato(Integer idRol, Integer legajo, boolean activo) {
        Candidato c = new Candidato(legajo);
        c.setIdRol(idRol);
        c.setEstaActivo(activo);
        return c;
    }
}