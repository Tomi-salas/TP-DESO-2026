package com.deso.api.auditoria;

import java.util.List;
import java.util.Optional;

public interface IRegistroAuditoriaDAO {

    RegistroAuditoria guardar(RegistroAuditoria registro);

    Optional<RegistroAuditoria> buscarPorId(Integer idRegistro);

    List<RegistroAuditoria> listarTodos();
}
