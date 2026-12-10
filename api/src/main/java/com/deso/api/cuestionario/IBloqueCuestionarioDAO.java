package com.deso.api.cuestionario;

import java.util.List;
import java.util.Optional;

public interface IBloqueCuestionarioDAO {

    BloqueCuestionario guardar(BloqueCuestionario bloque);

    BloqueCuestionario modificar(BloqueCuestionario bloque);

    Optional<BloqueCuestionario> buscarPorId(Integer idBloqueCuestionario);

    List<BloqueCuestionario> buscarPorCuestionario(Integer idCuestionario);
}
