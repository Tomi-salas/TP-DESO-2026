package com.deso.api.opcionrespuesta;

import java.util.List;
import java.util.Optional;

public interface IOpcionRespuestaDAO {

    OpcionRespuesta guardar(OpcionRespuesta opcionRespuesta);

    OpcionRespuesta modificar(OpcionRespuesta opcionRespuesta);

    void eliminar(Integer idOpcionRespuesta);

    Optional<OpcionRespuesta> buscarPorId(Integer idOpcionRespuesta);

    List<OpcionRespuesta> buscarPorNombre(String nombre);

    boolean existeNombreActivo(String nombre, Integer idAExcluir);

    boolean estaEnUso(Integer idOpcionRespuesta);

    long contarPreguntasActivas(Integer idOpcionRespuesta);

    long contarUsos(Integer idOpcionRespuesta);
}