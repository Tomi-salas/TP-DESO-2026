package com.deso.api.puesto;

import java.util.List;
import java.util.Optional;

public interface IPuestoDAO {

    Puesto guardar(Puesto puesto);

    Puesto modificar(Puesto puesto);

    void eliminar(Integer codigo);

    void eliminarPorId(Integer idPuesto);

    Optional<Puesto> buscarPorId(Integer idPuesto);

    Optional<Puesto> buscarPorCodigo(Integer codigo);

    List<Puesto> buscarPorFiltros(String codigo, String nombre, String empresa);

    List<String> buscarEmpresasActivas();

    boolean existeNombreActivoEnEmpresa(String nombre, String empresa, Integer codigoAExcluir);

    long contarEvaluaciones(Integer codigo);

    long contarCuestionarios(Integer codigo);

    long contarCuestionariosPendientes(Integer codigo);
}
