package com.deso.api.factor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class FactorDAOImpl implements IFactorDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Factor guardar(Factor factor) {
        entityManager.persist(factor);
        return factor;
    }

    @Override
    public Factor modificar(Factor factor) {
        return entityManager.merge(factor);
    }

    @Override
    public void eliminar(Integer idFactor) {
        Factor factor = entityManager.find(Factor.class, idFactor);
        if (factor != null) {
            factor.setEstaActivo(false);
            entityManager.merge(factor);
        }
    }

    @Override
    public Optional<Factor> buscarPorId(Integer idFactor) {
        List<Factor> resultados = entityManager.createQuery(
                        "SELECT f FROM Factor f "
                                + "JOIN FETCH f.competencia "
                                + "WHERE f.idFactor = :idFactor",
                        Factor.class)
                .setParameter("idFactor", idFactor)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Factor> buscarPorCodigo(Integer codigo) {
        List<Factor> resultados = entityManager.createQuery(
                        "SELECT f FROM Factor f "
                                + "JOIN FETCH f.competencia "
                                + "WHERE f.codigo = :codigo",
                        Factor.class)
                .setParameter("codigo", codigo)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Factor> buscarPorCompetencia(Integer codigoCompetencia) {
        return entityManager.createQuery(
                        "SELECT f FROM Factor f "
                                + "JOIN FETCH f.competencia c "
                                + "WHERE f.estaActivo = true "
                                + "AND c.estaActivo = true "
                                + "AND c.codigo = :codigoCompetencia "
                                + "ORDER BY f.nroOrden ASC",
                        Factor.class)
                .setParameter("codigoCompetencia", codigoCompetencia)
                .getResultList();
    }

    @Override
    public List<Factor> buscarPorFiltros(String nombreCompetencia, String nombreFactor) {
        String filtroCompetencia = (nombreCompetencia == null)
                ? ""
                : nombreCompetencia.trim().toLowerCase();
        String filtroFactor = (nombreFactor == null)
                ? ""
                : nombreFactor.trim().toLowerCase();

        return entityManager.createQuery(
                        "SELECT f FROM Factor f "
                                + "JOIN FETCH f.competencia c "
                                + "WHERE f.estaActivo = true "
                                + "AND c.estaActivo = true "
                                + "AND LOWER(c.nombre) LIKE :filtroCompetencia "
                                + "AND LOWER(f.nombre) LIKE :filtroFactor "
                                + "ORDER BY f.nombre ASC",
                        Factor.class)
                .setParameter("filtroCompetencia", "%" + filtroCompetencia + "%")
                .setParameter("filtroFactor", "%" + filtroFactor + "%")
                .getResultList();
    }

    @Override
    public boolean existeNombreActivoEnCompetencia(
            String nombre, Integer codigoCompetencia, Integer codigoAExcluir) {
        if (nombre == null || nombre.isBlank() || codigoCompetencia == null) {
            return false;
        }
        String nombreNormalizado = nombre.trim().toLowerCase();
        String jpql = "SELECT COUNT(f) FROM Factor f "
                + "JOIN f.competencia c "
                + "WHERE f.estaActivo = true "
                + "AND c.codigo = :codigoCompetencia "
                + "AND LOWER(f.nombre) = :nombre";
        if (codigoAExcluir != null) {
            jpql += " AND f.codigo <> :codigoAExcluir";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("codigoCompetencia", codigoCompetencia)
                .setParameter("nombre", nombreNormalizado);
        if (codigoAExcluir != null) {
            query.setParameter("codigoAExcluir", codigoAExcluir);
        }

        return query.getSingleResult() > 0;
    }

    @Override
    public boolean existeOrdenActivoEnCompetencia(
            Integer codigoCompetencia, Integer nroOrden, Integer codigoAExcluir) {
        if (nroOrden == null || codigoCompetencia == null) {
            return false;
        }
        String jpql = "SELECT COUNT(f) FROM Factor f "
                + "JOIN f.competencia c "
                + "WHERE f.estaActivo = true "
                + "AND c.codigo = :codigoCompetencia "
                + "AND f.nroOrden = :nroOrden";
        if (codigoAExcluir != null) {
            jpql += " AND f.codigo <> :codigoAExcluir";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("codigoCompetencia", codigoCompetencia)
                .setParameter("nroOrden", nroOrden);
        if (codigoAExcluir != null) {
            query.setParameter("codigoAExcluir", codigoAExcluir);
        }

        return query.getSingleResult() > 0;
    }

    @Override
    public List<Factor> buscarActivosPorFiltros(Integer codigoCompetencia, Integer codigoFactor) {
        StringBuilder jpql = new StringBuilder(
                "SELECT f FROM Factor f JOIN FETCH f.competencia c "
                        + "WHERE f.estaActivo = true AND c.estaActivo = true");
        if (codigoCompetencia != null) {
            jpql.append(" AND c.codigo = :codigoCompetencia");
        }
        if (codigoFactor != null) {
            jpql.append(" AND f.codigo = :codigoFactor");
        }
        jpql.append(" ORDER BY f.nombre ASC");

        var query = entityManager.createQuery(jpql.toString(), Factor.class);
        if (codigoCompetencia != null) {
            query.setParameter("codigoCompetencia", codigoCompetencia);
        }
        if (codigoFactor != null) {
            query.setParameter("codigoFactor", codigoFactor);
        }
        return query.getResultList();
    }

    @Override
    public long contarPreguntasActivas(Integer idFactor) {
        if (idFactor == null) {
            return 0L;
        }
        return entityManager.createQuery(
                        "SELECT COUNT(p) FROM Pregunta p "
                                + "WHERE p.factor.idFactor = :idFactor AND p.estaActiva = true",
                        Long.class)
                .setParameter("idFactor", idFactor)
                .getSingleResult();
    }

    @Override
    public void darDeBajaPreguntasDeFactor(Integer idFactor) {
        if (idFactor == null) {
            return;
        }
        entityManager.createQuery(
                        "UPDATE Pregunta p SET p.estaActiva = false "
                                + "WHERE p.factor.idFactor = :idFactor AND p.estaActiva = true")
                .setParameter("idFactor", idFactor)
                .executeUpdate();
    }
}