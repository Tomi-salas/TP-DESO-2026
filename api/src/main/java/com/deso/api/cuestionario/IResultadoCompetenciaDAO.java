package com.deso.api.cuestionario;

import java.util.List;

public interface IResultadoCompetenciaDAO {

    ResultadoCompetencia guardar(ResultadoCompetencia resultado);

    List<ResultadoCompetencia> buscarPorCuestionario(Integer idCuestionario);
}
