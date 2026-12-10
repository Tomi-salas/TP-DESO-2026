package com.deso.api.cuestionario;

import java.util.List;
import java.util.Optional;

public interface ICuestionarioDAO {

    Cuestionario guardar(Cuestionario cuestionario);

    Cuestionario modificar(Cuestionario cuestionario);

    Optional<Cuestionario> buscarPorId(Integer idCuestionario);

    Optional<Cuestionario> buscarActivoPorCandidato(Integer legajo);

    List<Cuestionario> buscarPorEstado(EstadoCuestionario estado);

    List<Cuestionario> buscarVencidos();

    List<Cuestionario> buscarSinContestar();

    List<Cuestionario> buscarPorEvaluacion(Integer idEvaluacion);

    boolean existsByClaveAcceso(String claveAcceso);
}
