package com.deso.api.usuario;

import java.util.List;
import java.util.Optional;

public interface ICandidatoDAO {

    Candidato guardar(Candidato candidato);

    Candidato modificar(Candidato candidato);

    void eliminar(Integer legajo);

    Optional<Candidato> buscarPorId(Integer idRol);

    Optional<Candidato> buscarPorLegajo(Integer legajo);

    List<Candidato> buscarPorFiltros(String nombre, String apellido, String nroCandidato);

    Optional<Candidato> buscarPorDocumento(String tipoDoc, String nroDoc);

    Optional<Candidato> buscarActivoPorDocumento(String tipoDoc, String nroDoc);
}
