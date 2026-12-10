package com.deso.api.auditoria;

import java.util.List;
import java.util.Optional;

public interface IRegistroEjecucionProcesoDAO {

    RegistroEjecucionProceso guardar(RegistroEjecucionProceso registro);

    Optional<RegistroEjecucionProceso> buscarPorId(Integer idRegistro);

    List<RegistroEjecucionProceso> listarTodos();
}
