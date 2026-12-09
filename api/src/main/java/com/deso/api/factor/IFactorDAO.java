package com.deso.api.factor;

import java.util.List;
import java.util.Optional;

public interface IFactorDAO {

    Factor guardar(Factor factor);

    Factor modificar(Factor factor);

    void eliminar(Integer idFactor);

    Optional<Factor> buscarPorId(Integer idFactor);

    Optional<Factor> buscarPorCodigo(Integer codigo);

    List<Factor> buscarPorCompetencia(Integer codigoCompetencia);

    List<Factor> buscarPorFiltros(String nombreCompetencia, String nombreFactor);

    boolean existeNombreActivoEnCompetencia(String nombre, Integer codigoCompetencia, Integer codigoAExcluir);

    boolean existeOrdenActivoEnCompetencia(Integer codigoCompetencia, Integer nroOrden, Integer codigoAExcluir);

    List<Factor> buscarActivosPorFiltros(Integer codigoCompetencia, Integer codigoFactor);

    long contarPreguntasActivas(Integer idFactor);

    void darDeBajaPreguntasDeFactor(Integer idFactor);
}