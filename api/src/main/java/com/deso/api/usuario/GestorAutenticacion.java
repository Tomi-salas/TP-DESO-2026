package com.deso.api.usuario;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.usuario.dto.CredencialesAutenticacion;
import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;
import com.deso.api.usuario.dto.SolicitudIngresoCandidatoDTO;
import com.deso.api.usuario.dto.SolicitudIngresoConsultorDTO;
import com.deso.api.usuario.strategy.EstrategiaAutenticacion;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor del CU01 encargado de coordinar la autenticación de Consultores y Candidatos
 * delegando la validación al patrón Strategy mediante un mapa de estrategias por {@link TipoDeLogueo}.
 */
@Service
public class GestorAutenticacion {

    private final Map<TipoDeLogueo, EstrategiaAutenticacion> estrategias;
    private final IUsuarioDAO usuarioDAO;
    private final ICuestionarioDAO cuestionarioDAO;

    public GestorAutenticacion(
            List<EstrategiaAutenticacion> listaEstrategias,
            IUsuarioDAO usuarioDAO,
            ICuestionarioDAO cuestionarioDAO) {
        this.estrategias = new EnumMap<>(TipoDeLogueo.class);
        for (EstrategiaAutenticacion estrategia : listaEstrategias) {
            this.estrategias.put(estrategia.obtenerTipo(), estrategia);
        }
        this.usuarioDAO = usuarioDAO;
        this.cuestionarioDAO = cuestionarioDAO;
    }

    /**
     * Autentica un usuario delegando a la estrategia correspondiente al tipo de logueo.
     *
     * @param tipo tipo de logueo (CONSULTOR o CANDIDATO)
     * @param credenciales datos de acceso del usuario
     * @return datos del usuario autenticado
     */
    @Transactional(noRollbackFor = AutenticacionFallidaException.class)
    public RespuestaAutenticacionDTO autenticar(
            TipoDeLogueo tipo, CredencialesAutenticacion credenciales) {
        EstrategiaAutenticacion estrategia = estrategias.get(tipo);
        if (estrategia == null) {
            throw new ReglaNegocioException("Tipo de autenticación no soportado: " + tipo);
        }
        return estrategia.autenticar(credenciales);
    }

    /**
     * Autentica un Consultor mediante su usuario y contraseña (LDAP).
     *
     * @param solicitud credenciales del consultor
     * @return información de sesión del consultor
     */
    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO autenticarConsultor(SolicitudIngresoConsultorDTO solicitud) {
        return autenticar(TipoDeLogueo.CONSULTOR, solicitud);
    }

    /**
     * Autentica un Candidato mediante documento y clave de acceso al cuestionario.
     *
     * @param solicitud credenciales del candidato
     * @return información de sesión del candidato
     */
    @Transactional(noRollbackFor = AutenticacionFallidaException.class)
    public RespuestaAutenticacionDTO autenticarCandidato(SolicitudIngresoCandidatoDTO solicitud) {
        return autenticar(TipoDeLogueo.CANDIDATO, solicitud);
    }

    /**
     * Recupera los datos de perfil y rol activo de un usuario por su identificador.
     *
     * @param idUsuario identificador interno del usuario
     * @return información del usuario y su rol activo
     */
    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO obtenerUsuarioPorId(Integer idUsuario) {
        Usuario usuario = usuarioDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un usuario con el ID indicado"));

        Optional<Consultor> consultorOpt = usuario.obtenerRolConsultorActivo();
        if (consultorOpt.isPresent()) {
            Consultor consultor = consultorOpt.get();
            return RespuestaAutenticacionDTO.builder()
                    .idUsuario(usuario.getIdUsuario())
                    .idRol(consultor.getIdRol())
                    .rol("CONSULTOR")
                    .nombreUsuario(usuario.getNombreUsuario())
                    .nombre(usuario.getNombre())
                    .apellido(usuario.getApellido())
                    .tipoDocumento(usuario.getTipoDocumento())
                    .nroDocumento(usuario.getNroDocumento())
                    .legajo(consultor.getLegajoConsultor())
                    .build();
        }

        Optional<Candidato> candidatoOpt = usuario.obtenerRolCandidatoActivo();
        if (candidatoOpt.isPresent()) {
            Candidato candidato = candidatoOpt.get();
            Integer idCuestionario = cuestionarioDAO.buscarActivoPorCandidato(candidato.getLegajoCandidato())
                    .map(Cuestionario::getIdCuestionario)
                    .orElse(null);
            return RespuestaAutenticacionDTO.builder()
                    .idUsuario(usuario.getIdUsuario())
                    .idRol(candidato.getIdRol())
                    .rol("CANDIDATO")
                    .nombreUsuario(usuario.getNombreUsuario())
                    .nombre(usuario.getNombre())
                    .apellido(usuario.getApellido())
                    .tipoDocumento(usuario.getTipoDocumento())
                    .nroDocumento(usuario.getNroDocumento())
                    .legajo(candidato.getLegajoCandidato())
                    .idCuestionario(idCuestionario)
                    .build();
        }

        throw new ReglaNegocioException("El usuario no tiene un rol activo");
    }
}