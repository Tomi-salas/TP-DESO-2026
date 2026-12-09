package com.deso.api.competencia;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CompetenciaDAOImpl implements ICompetenciaDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Competencia guardar(Competencia competencia) {
        entityManager.persist(competencia);
        return competencia;
    }

    @Override
    public Competencia modificar(Competencia competencia) {
        return entityManager.merge(competencia);
    }

    @Override
    public void eliminar(Integer idCompetencia) {
        Competencia competencia = entityManager.find(Competencia.class, idCompetencia);
        if (competencia != null) {
            competencia.setEstaActivo(false);
            entityManager.merge(competencia);
        }
    }

    @Override
    public Optional<Competencia> buscarPorId(Integer idCompetencia) {
        return Optional.ofNullable(entityManager.find(Competencia.class, idCompetencia));
    }

    @Override
    public Optional<Competencia> buscarPorCodigo(Integer codigo) {
        List<Competencia> resultados = entityManager.createQuery(
                        "SELECT c FROM Competencia c WHERE c.codigo = :codigo",
                        Competencia.class)
                .setParameter("codigo", codigo)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Competencia> buscarPorNombre(String nombre) {
        String filtro = (nombre == null) ? "" : nombre.trim().toLowerCase();
        return entityManager.createQuery(
                        "SELECT c FROM Competencia c "
                                + "WHERE c.estaActivo = true "
                                + "AND LOWER(c.nombre) LIKE :filtro "
                                + "ORDER BY c.codigo ASC",
                        Competencia.class)
                .setParameter("filtro", "%" + filtro + "%")
                .getResultList();
    }

    @Override
    public boolean existeNombreActivo(String nombre, Integer codigoAExcluir) {
        if (nombre == null || nombre.isBlank()) {
            return false;
        }
        String nombreNormalizado = nombre.trim().toLowerCase();
        String jpql = "SELECT COUNT(c) FROM Competencia c "
                + "WHERE c.estaActivo = true "
                + "AND LOWER(c.nombre) = :nombre";
        if (codigoAExcluir != null) {
            jpql += " AND c.codigo <> :codigoAExcluir";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("nombre", nombreNormalizado);
        if (codigoAExcluir != null) {
            query.setParameter("codigoAExcluir", codigoAExcluir);
        }

        return query.getSingleResult() > 0;
    }

    @Override
    public long contarFactoresActivos(Integer codigo) {
        if (codigo == null) {
            return 0L;
        }
        return entityManager.createQuery(
                        "SELECT COUNT(f) FROM Factor f "
                                + "JOIN f.competencia c "
                                + "WHERE f.estaActivo = true AND c.codigo = :codigo",
                        Long.class)
                .setParameter("codigo", codigo)
                .getSingleResult();
    }

    @Override
    public long contarPuestosActivosQueLaRequieren(Integer codigo) {
        if (codigo == null) {
            return 0L;
        }
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM puesto_competencia pc "
                                + "JOIN puesto p ON p.id_puesto = pc.id_puesto "
                                + "JOIN competencia c ON c.id_competencia = pc.id_competencia "
                                + "WHERE p.esta_activo = true AND c.codigo = :codigo")
                .setParameter("codigo", codigo)
                .getSingleResult();
        return count.longValue();
    }
}