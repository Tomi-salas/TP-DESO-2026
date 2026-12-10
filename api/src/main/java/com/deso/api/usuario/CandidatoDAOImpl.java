package com.deso.api.usuario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CandidatoDAOImpl implements ICandidatoDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Candidato guardar(Candidato candidato) {
        if (candidato.getUsuario() != null && candidato.getUsuario().getIdUsuario() == null) {
            entityManager.persist(candidato.getUsuario());
        }
        entityManager.persist(candidato);
        return candidato;
    }

    @Override
    public Candidato modificar(Candidato candidato) {
        if (candidato.getUsuario() != null && candidato.getUsuario().getIdUsuario() != null) {
            Usuario usuarioActualizado = entityManager.merge(candidato.getUsuario());
            candidato.setUsuario(usuarioActualizado);
        }
        return entityManager.merge(candidato);
    }

    @Override
    public void eliminar(Integer legajo) {
        buscarPorLegajo(legajo).ifPresent(candidato -> {
            candidato.setEstaActivo(false);
            entityManager.merge(candidato);
        });
    }

    @Override
    public Optional<Candidato> buscarPorId(Integer idRol) {
        if (idRol == null) {
            return Optional.empty();
        }
        List<Candidato> resultados = entityManager.createQuery(
                        "SELECT c FROM Candidato c "
                                + "JOIN FETCH c.usuario "
                                + "WHERE c.idRol = :idRol",
                        Candidato.class)
                .setParameter("idRol", idRol)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Candidato> buscarPorLegajo(Integer legajo) {
        if (legajo == null) {
            return Optional.empty();
        }
        List<Candidato> resultados = entityManager.createQuery(
                        "SELECT c FROM Candidato c "
                                + "JOIN FETCH c.usuario "
                                + "WHERE c.legajoCandidato = :legajo",
                        Candidato.class)
                .setParameter("legajo", legajo)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Candidato> buscarPorFiltros(String nombre, String apellido, String nroCandidato) {
        String filtroNombre = (nombre == null) ? "" : nombre.trim().toLowerCase();
        String filtroApellido = (apellido == null) ? "" : apellido.trim().toLowerCase();
        String filtroNro = (nroCandidato == null) ? "" : nroCandidato.trim().toLowerCase();

        return entityManager.createQuery(
                        "SELECT c FROM Candidato c "
                                + "JOIN FETCH c.usuario u "
                                + "WHERE c.estaActivo = true "
                                + "AND LOWER(u.nombre) LIKE :filtroNombre "
                                + "AND LOWER(u.apellido) LIKE :filtroApellido "
                                + "AND LOWER(CAST(c.legajoCandidato AS string)) LIKE :filtroNro "
                                + "ORDER BY u.apellido ASC, u.nombre ASC, c.legajoCandidato ASC",
                        Candidato.class)
                .setParameter("filtroNombre", "%" + filtroNombre + "%")
                .setParameter("filtroApellido", "%" + filtroApellido + "%")
                .setParameter("filtroNro", "%" + filtroNro + "%")
                .getResultList();
    }

    @Override
    public Optional<Candidato> buscarPorDocumento(String tipoDoc, String nroDoc) {
        if (tipoDoc == null || tipoDoc.isBlank() || nroDoc == null || nroDoc.isBlank()) {
            return Optional.empty();
        }
        List<Candidato> resultados = entityManager.createQuery(
                        "SELECT c FROM Candidato c "
                                + "JOIN FETCH c.usuario u "
                                + "WHERE LOWER(u.tipoDocumento) = :tipoDoc "
                                + "AND LOWER(u.nroDocumento) = :nroDoc",
                        Candidato.class)
                .setParameter("tipoDoc", tipoDoc.trim().toLowerCase())
                .setParameter("nroDoc", nroDoc.trim().toLowerCase())
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Candidato> buscarActivoPorDocumento(String tipoDoc, String nroDoc) {
        if (tipoDoc == null || tipoDoc.isBlank() || nroDoc == null || nroDoc.isBlank()) {
            return Optional.empty();
        }
        List<Candidato> resultados = entityManager.createQuery(
                        "SELECT c FROM Candidato c "
                                + "JOIN FETCH c.usuario u "
                                + "WHERE c.estaActivo = true "
                                + "AND LOWER(u.tipoDocumento) = :tipoDoc "
                                + "AND LOWER(u.nroDocumento) = :nroDoc",
                        Candidato.class)
                .setParameter("tipoDoc", tipoDoc.trim().toLowerCase())
                .setParameter("nroDoc", nroDoc.trim().toLowerCase())
                .getResultList();
        return resultados.stream().findFirst();
    }
}
