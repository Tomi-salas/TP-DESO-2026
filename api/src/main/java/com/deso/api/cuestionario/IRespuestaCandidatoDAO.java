package com.deso.api.cuestionario;

import java.util.List;

public interface IRespuestaCandidatoDAO {

    RespuestaCandidato guardar(RespuestaCandidato respuesta);

    List<RespuestaCandidato> buscarPorCuestionario(Integer idCuestionario);
}
