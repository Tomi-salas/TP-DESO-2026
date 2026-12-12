package com.deso.api.usuario;

import com.deso.api.configuracion.ExcepcionApi;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GestorAutenticacion {

    private final IUsuarioDAO usuarioDAO;
    private final ICandidatoDAO candidatoDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IAdaptadorLDAP adaptadorLDAP;

    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO autenticarConsultor(SolicitudIngresoConsultorDTO solicitud) {
        String nombreUsuario = solicitud.getNombreUsuario().trim().toUpperCase();

        Usuario usuario = usuarioDAO.buscarPorNombreUsuario(nombreUsuario)
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.UNAUTHORIZED,
                        "Los datos ingresados son incorrectos"
                ));

        Consultor consultor = usuario.obtenerRolConsultorActivo()
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.FORBIDDEN,
                        "El usuario no posee un rol de consultor activo"
                ));

        if (!adaptadorLDAP.autenticar(nombreUsuario, solicitud.getContrasena())) {
            throw new ExcepcionApi(
                    HttpStatus.UNAUTHORIZED,
                    "Los datos ingresados son incorrectos"
            );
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

    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO autenticarCandidato(SolicitudIngresoCandidatoDTO solicitud) {
        String tipoDoc = solicitud.getTipoDocumento().trim().toUpperCase();
        String nroDoc = solicitud.getNroDocumento().trim();
        String clave = solicitud.getClaveAcceso().trim();

        Candidato candidato = candidatoDAO.buscarActivoPorDocumento(tipoDoc, nroDoc)
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.UNAUTHORIZED,
                        "Los datos ingresados son incorrectos"
                ));

        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(candidato.getLegajoCandidato())
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.UNAUTHORIZED,
                        "El candidato no posee un cuestionario activo"
                ));

        if (!cuestionario.getClaveAcceso().equals(clave)) {
            throw new ExcepcionApi(
                    HttpStatus.UNAUTHORIZED,
                    "Los datos ingresados son incorrectos"
            );
        }

        if (cuestionario.getCantidadAccesos() != null
                && cuestionario.getAccesosPermitidos() != null
                && cuestionario.getCantidadAccesos() >= cuestionario.getAccesosPermitidos()) {
            throw new ExcepcionApi(
                    HttpStatus.FORBIDDEN,
                    "Se alcanzó la cantidad máxima de accesos permitidos para el cuestionario"
            );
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

    @Transactional(readOnly = true)
    public RespuestaAutenticacionDTO obtenerUsuarioPorId(Integer idUsuario) {
        Usuario usuario = usuarioDAO.buscarPorId(idUsuario)
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.NOT_FOUND,
                        "No existe un usuario con el ID indicado"
                ));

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

        throw new ExcepcionApi(HttpStatus.FORBIDDEN, "El usuario no tiene un rol activo");
    }
}