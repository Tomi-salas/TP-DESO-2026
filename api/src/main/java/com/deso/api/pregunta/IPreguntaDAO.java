package com.deso.api.pregunta;

import java.util.List;
import java.util.Optional;

public interface IPreguntaDAO {

    Pregunta guardar(Pregunta pregunta);

    Pregunta modificar(Pregunta pregunta);

    void eliminar(Integer idPregunta);

    Optional<Pregunta> buscarPorId(Integer idPregunta);

    List<Pregunta> buscarPorFiltros(Integer codigoCompetencia, Integer codigoFactor, String nombre);

    List<Pregunta> buscarPorFactor(Integer codigoFactor);

    boolean existePorNombreEnFactor(String nombre, Integer codigoFactor);

    boolean existePorPreguntaEnFactor(String pregunta, Integer codigoFactor);

    boolean existeOtraPorNombreEnFactor(String nombre, Integer codigoFactor, Integer idPregunta);

    boolean existeOtraPorPreguntaEnFactor(String pregunta, Integer codigoFactor, Integer idPregunta);
}
