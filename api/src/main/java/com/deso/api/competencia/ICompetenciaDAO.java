package com.deso.api.competencia;

import java.util.List;
import java.util.Optional;

public interface ICompetenciaDAO {

    Competencia guardar(Competencia competencia);

    Competencia modificar(Competencia competencia);

    void eliminar(Integer idCompetencia);

    Optional<Competencia> buscarPorId(Integer idCompetencia);

    Optional<Competencia> buscarPorCodigo(Integer codigo);

    List<Competencia> buscarPorNombre(String nombre);

    boolean existeNombreActivo(String nombre, Integer codigoAExcluir);

    long contarFactoresActivos(Integer codigo);

    long contarPuestosActivosQueLaRequieren(Integer codigo);
}