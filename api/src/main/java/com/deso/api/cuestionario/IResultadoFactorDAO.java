package com.deso.api.cuestionario;

import java.util.List;

public interface IResultadoFactorDAO {

    ResultadoFactor guardar(ResultadoFactor resultado);

    List<ResultadoFactor> buscarPorCuestionario(Integer idCuestionario);
}
