package com.deso.api.pregunta;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PreguntaDAOImpl implements IPreguntaDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Pregunta guardar(Pregunta pregunta) {
        entityManager.persist(pregunta);
        return pregunta;
    }

    @Override
    public Pregunta modificar(Pregunta pregunta) {
        return entityManager.merge(pregunta);
    }

    @Override
    public void eliminar(Integer idPregunta) {
        if (idPregunta == null) {
            return;
        }
        Pregunta pregunta = entityManager.find(Pregunta.class, idPregunta);
        if (pregunta != null) {
            pregunta.setEstaActiva(false);
            entityManager.merge(pregunta);
        }
    }

    @Override
    public Optional<Pregunta> buscarPorId(Integer idPregunta) {
        if (idPregunta == null) {
            return Optional.empty();
        }
        List<Pregunta> resultados = entityManager.createQuery(
                        "SELECT DISTINCT p FROM Pregunta p "
                                + "JOIN FETCH p.factor f "
                                + "JOIN FETCH f.competencia "
                                + "JOIN FETCH p.opcionRespuesta "
                                + "LEFT JOIN FETCH p.opciones op "
                                + "LEFT JOIN FETCH op.itemOpcion "
                                + "WHERE p.idPregunta = :idPregunta",
                        Pregunta.class)
                .setParameter("idPregunta", idPregunta)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Pregunta> buscarPorFiltros(
            Integer codigoCompetencia, Integer codigoFactor, String nombre) {
        StringBuilder jpql = new StringBuilder(
                "SELECT DISTINCT p FROM Pregunta p "
                        + "JOIN FETCH p.factor f "
                        + "JOIN FETCH f.competencia c "
                        + "JOIN FETCH p.opcionRespuesta "
                        + "LEFT JOIN FETCH p.opciones op "
                        + "LEFT JOIN FETCH op.itemOpcion "
                        + "WHERE p.estaActiva = true "
                        + "AND f.estaActivo = true "
                        + "AND c.estaActivo = true");

        if (codigoCompetencia != null) {
            jpql.append(" AND c.codigo = :codigoCompetencia");
        }
        if (codigoFactor != null) {
            jpql.append(" AND f.codigo = :codigoFactor");
        }
        boolean filtrarPorNombre = nombre != null && !nombre.isBlank();
        if (filtrarPorNombre) {
            jpql.append(" AND LOWER(p.nombre) LIKE :filtroNombre");
        }
        jpql.append(" ORDER BY c.nombre ASC, f.nombre ASC, p.nombre ASC");

        var query = entityManager.createQuery(jpql.toString(), Pregunta.class);
        if (codigoCompetencia != null) {
            query.setParameter("codigoCompetencia", codigoCompetencia);
        }
        if (codigoFactor != null) {
            query.setParameter("codigoFactor", codigoFactor);
        }
        if (filtrarPorNombre) {
            query.setParameter("filtroNombre", "%" + nombre.trim().toLowerCase() + "%");
        }
        return query.getResultList();
    }

    @Override
    public List<Pregunta> buscarPorFactor(Integer codigoFactor) {
        if (codigoFactor == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        "SELECT DISTINCT p FROM Pregunta p "
                                + "JOIN FETCH p.factor f "
                                + "JOIN FETCH f.competencia "
                                + "JOIN FETCH p.opcionRespuesta "
                                + "LEFT JOIN FETCH p.opciones op "
                                + "LEFT JOIN FETCH op.itemOpcion "
                                + "WHERE p.estaActiva = true "
                                + "AND f.estaActivo = true "
                                + "AND f.codigo = :codigoFactor "
                                + "ORDER BY p.idPregunta ASC",
                        Pregunta.class)
                .setParameter("codigoFactor", codigoFactor)
                .getResultList();
    }

    @Override
    public boolean existePorNombreEnFactor(String nombre, Integer codigoFactor) {
        return existeOtraPorNombreEnFactor(nombre, codigoFactor, null);
    }

    @Override
    public boolean existePorPreguntaEnFactor(String pregunta, Integer codigoFactor) {
        return existeOtraPorPreguntaEnFactor(pregunta, codigoFactor, null);
    }

    @Override
    public boolean existeOtraPorNombreEnFactor(
            String nombre, Integer codigoFactor, Integer idPregunta) {
        if (nombre == null || nombre.isBlank() || codigoFactor == null) {
            return false;
        }
        String jpql = "SELECT COUNT(p) FROM Pregunta p "
                + "JOIN p.factor f "
                + "WHERE p.estaActiva = true "
                + "AND f.codigo = :codigoFactor "
                + "AND LOWER(p.nombre) = :nombre";
        if (idPregunta != null) {
            jpql += " AND p.idPregunta <> :idPregunta";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("codigoFactor", codigoFactor)
                .setParameter("nombre", nombre.trim().toLowerCase());
        if (idPregunta != null) {
            query.setParameter("idPregunta", idPregunta);
        }
        return query.getSingleResult() > 0;
    }

    @Override
    public boolean existeOtraPorPreguntaEnFactor(
            String pregunta, Integer codigoFactor, Integer idPregunta) {
        if (pregunta == null || pregunta.isBlank() || codigoFactor == null) {
            return false;
        }
        String jpql = "SELECT COUNT(p) FROM Pregunta p "
                + "JOIN p.factor f "
                + "WHERE p.estaActiva = true "
                + "AND f.codigo = :codigoFactor "
                + "AND LOWER(p.pregunta) = :pregunta";
        if (idPregunta != null) {
            jpql += " AND p.idPregunta <> :idPregunta";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("codigoFactor", codigoFactor)
                .setParameter("pregunta", pregunta.trim().toLowerCase());
        if (idPregunta != null) {
            query.setParameter("idPregunta", idPregunta);
        }
        return query.getSingleResult() > 0;
    }
}
