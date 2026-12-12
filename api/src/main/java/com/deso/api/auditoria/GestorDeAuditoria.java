package com.deso.api.auditoria;

import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.usuario.IUsuarioDAO;
import com.deso.api.usuario.Usuario;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor transversal encargado de registrar operaciones de ALTA, MODIFICACION y BAJA
 * en la tabla {@code registro_auditoria}.
 */
@Service
public class GestorDeAuditoria {

    private static final String USUARIO_SISTEMA = "SISTEMA";

    private final IRegistroAuditoriaDAO registroAuditoriaDAO;
    private final IUsuarioDAO usuarioDAO;

    public GestorDeAuditoria(
            IRegistroAuditoriaDAO registroAuditoriaDAO,
            IUsuarioDAO usuarioDAO) {
        this.registroAuditoriaDAO = registroAuditoriaDAO;
        this.usuarioDAO = usuarioDAO;
    }

    /**
     * Registra un evento de auditoría asociado al usuario que ejecutó la acción.
     * Si {@code idUsuario} es nulo (por ejemplo antes de integrar autenticación), utiliza el usuario SISTEMA.
     *
     * @param idUsuario identificador del usuario actor (opcional)
     * @param accion acción ejecutada (ALTA, MODIFICACION, BAJA)
     * @param entidad nombre de la entidad afectada
     * @param idEntidad identificador de la entidad afectada
     * @return registro de auditoría persistido
     */
    @Transactional
    public RegistroAuditoria registrar(
            Integer idUsuario, String accion, String entidad, Integer idEntidad) {
        Usuario usuario = resolverUsuario(idUsuario);

        RegistroAuditoria registro = new RegistroAuditoria();
        registro.setUsuario(usuario);
        registro.setFecha(LocalDate.now());
        registro.setHora(LocalTime.now());
        registro.setAccion(accion != null ? accion.trim().toUpperCase() : "OPERACION");
        registro.setEntidadAfectada(entidad != null ? entidad.trim() : "Desconocida");
        registro.setIdEntidadAfectada(idEntidad != null ? idEntidad : 0);

        return registroAuditoriaDAO.guardar(registro);
    }

    private Usuario resolverUsuario(Integer idUsuario) {
        if (idUsuario != null) {
            return usuarioDAO.buscarPorId(idUsuario)
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe el usuario con ID " + idUsuario + " para registrar auditoría"));
        }
        return usuarioDAO.buscarPorNombreUsuario(USUARIO_SISTEMA)
                .or(() -> usuarioDAO.buscarPorId(1))
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el usuario SISTEMA para registrar auditoría"));
    }
}
