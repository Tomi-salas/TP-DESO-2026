package com.deso.api.usuario.strategy;

import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.usuario.Consultor;
import com.deso.api.usuario.IUsuarioDAO;
import com.deso.api.usuario.TipoDeLogueo;
import com.deso.api.usuario.Usuario;
import com.deso.api.usuario.adapter.IAdaptadorLDAP;
import com.deso.api.usuario.dto.CredencialesAutenticacion;
import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;
import com.deso.api.usuario.dto.SolicitudIngresoConsultorDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Estrategia de autenticación para usuarios con rol Consultor validados contra LDAP.
 */
@Component
@RequiredArgsConstructor
public class EstrategiaAutenticacionConsultor implements EstrategiaAutenticacion {

    private static final String MSG_CREDENCIALES_INVALIDAS =
            "El usuario o la contraseña no son válidos";

    private final IUsuarioDAO usuarioDAO;
    private final IAdaptadorLDAP adaptadorLDAP;

    @Override
    public TipoDeLogueo obtenerTipo() {
        return TipoDeLogueo.CONSULTOR;
    }

    @Override
    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO autenticar(CredencialesAutenticacion credenciales) {
        if (!(credenciales instanceof SolicitudIngresoConsultorDTO solicitud)) {
            throw new AutenticacionFallidaException(MSG_CREDENCIALES_INVALIDAS);
        }

        String nombreUsuario = solicitud.getNombreUsuario().trim().toUpperCase();

        Usuario usuario = usuarioDAO.buscarPorNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new AutenticacionFallidaException(MSG_CREDENCIALES_INVALIDAS));

        Consultor consultor = usuario.obtenerRolConsultorActivo()
                .orElseThrow(() -> new AutenticacionFallidaException(
                        "El usuario no posee un rol de consultor activo"));

        if (!adaptadorLDAP.autenticar(nombreUsuario, solicitud.getContrasena())) {
            throw new AutenticacionFallidaException(MSG_CREDENCIALES_INVALIDAS);
        }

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
                .idCuestionario(null)
                .build();
    }
}