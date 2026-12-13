package com.deso.api.usuario.strategy;

import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.ICandidatoDAO;
import com.deso.api.usuario.TipoDeLogueo;
import com.deso.api.usuario.Usuario;
import com.deso.api.usuario.dto.CredencialesAutenticacion;
import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;
import com.deso.api.usuario.dto.SolicitudIngresoCandidatoDTO;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Estrategia de autenticación para usuarios con rol Candidato mediante documento y clave de acceso.
 * Si el cuestionario alcanzó el máximo de accesos permitidos, transiciona su estado a INCOMPLETO
 * sin revertir la transacción.
 */
@Component
@RequiredArgsConstructor
public class EstrategiaAutenticacionCandidato implements EstrategiaAutenticacion {

    private static final String MSG_DATOS_INVALIDOS =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";

    private final ICandidatoDAO candidatoDAO;
    private final ICuestionarioDAO cuestionarioDAO;

    @Override
    public TipoDeLogueo obtenerTipo() {
        return TipoDeLogueo.CANDIDATO;
    }

    @Override
    @Transactional(noRollbackFor = AutenticacionFallidaException.class)
    public RespuestaAutenticacionDTO autenticar(CredencialesAutenticacion credenciales) {
        if (!(credenciales instanceof SolicitudIngresoCandidatoDTO solicitud)) {
            throw new AutenticacionFallidaException(MSG_DATOS_INVALIDOS);
        }

        String tipoDoc = solicitud.getTipoDocumento().trim().toUpperCase();
        String nroDoc = solicitud.getNroDocumento().trim().toUpperCase();
        String clave = solicitud.getClaveAcceso().trim();

        Candidato candidato = candidatoDAO.buscarActivoPorDocumento(tipoDoc, nroDoc)
                .orElseThrow(() -> new AutenticacionFallidaException(MSG_DATOS_INVALIDOS));

        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(candidato.getLegajoCandidato())
                .orElseThrow(() -> new AutenticacionFallidaException(MSG_DATOS_INVALIDOS));

        if (cuestionario.getClaveAcceso() == null || !cuestionario.getClaveAcceso().equals(clave)) {
            throw new AutenticacionFallidaException(MSG_DATOS_INVALIDOS);
        }

        if (cuestionario.getCantidadAccesos() != null
                && cuestionario.getAccesosPermitidos() != null
                && cuestionario.getCantidadAccesos() >= cuestionario.getAccesosPermitidos()) {
            cuestionario.setEstado(EstadoCuestionario.INCOMPLETO);
            cuestionario.setFechaHoraCambioEstado(LocalDateTime.now());
            cuestionarioDAO.modificar(cuestionario);
            throw new AutenticacionFallidaException(
                    "Se alcanzó la cantidad máxima de accesos permitidos para el cuestionario");
        }

        Usuario usuario = candidato.getUsuario();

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
                .idCuestionario(cuestionario.getIdCuestionario())
                .build();
    }
}