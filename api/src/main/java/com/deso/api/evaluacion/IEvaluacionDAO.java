package com.deso.api.evaluacion;

import java.util.List;
import java.util.Optional;

public interface IEvaluacionDAO {

    Evaluacion guardar(Evaluacion evaluacion);

    Evaluacion modificar(Evaluacion evaluacion);

    Optional<Evaluacion> buscarPorId(Integer idEvaluacion);

    List<Evaluacion> buscarPorPuesto(Integer codigoPuesto);
}
