package com.deso.api.cuestionario;

import com.deso.api.pregunta.Pregunta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class BloqueCuestionarioDAOImpl implements IBloqueCuestionarioDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public BloqueCuestionario guardar(BloqueCuestionario bloque) {
        entityManager.persist(bloque);
        return bloque;
    }

    @Override
    public BloqueCuestionario modificar(BloqueCuestionario bloque) {
        return entityManager.merge(bloque);
    }

    @Override
    public Optional<BloqueCuestionario> buscarPorId(Integer idBloqueCuestionario) {
        if (idBloqueCuestionario == null) {
            return Optional.empty();
        }
        List<BloqueCuestionario> resultados = entityManager.createQuery(
                        "SELECT DISTINCT b FROM BloqueCuestionario b "
                                + "LEFT JOIN FETCH b.preguntas bp "
                                + "LEFT JOIN FETCH bp.respuesta "
                                + "LEFT JOIN FETCH bp.pregunta p "
                                + "LEFT JOIN FETCH p.factor f "
                                + "LEFT JOIN FETCH f.competencia "
                                + "WHERE b.idBloqueCuestionario = :idBloque",
                        BloqueCuestionario.class)
                .setParameter("idBloque", idBloqueCuestionario)
                .getResultList();

        if (!resultados.isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT p FROM Pregunta p "
                                    + "LEFT JOIN FETCH p.opciones op "
                                    + "LEFT JOIN FETCH op.itemOpcion "
                                    + "WHERE p IN ("
                                    + "SELECT bp.pregunta FROM BloquePregunta bp "
                                    + "WHERE bp.bloqueCuestionario.idBloqueCuestionario = :idBloque"
                                    + ")",
                            Pregunta.class)
                    .setParameter("idBloque", idBloqueCuestionario)
                    .getResultList();
        }
        return resultados.stream().findFirst();
    }

    @Override
    public List<BloqueCuestionario> buscarPorCuestionario(Integer idCuestionario) {
        if (idCuestionario == null) {
            return List.of();
        }
        List<BloqueCuestionario> bloques = entityManager.createQuery(
                        "SELECT DISTINCT b FROM BloqueCuestionario b "
                                + "LEFT JOIN FETCH b.preguntas bp "
                                + "LEFT JOIN FETCH bp.respuesta "
                                + "LEFT JOIN FETCH bp.pregunta p "
                                + "LEFT JOIN FETCH p.factor f "
                                + "LEFT JOIN FETCH f.competencia "
                                + "WHERE b.cuestionario.idCuestionario = :idCuestionario "
                                + "ORDER BY b.numeroBloque ASC",
                        BloqueCuestionario.class)
                .setParameter("idCuestionario", idCuestionario)
                .getResultList();

        if (!bloques.isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT p FROM Pregunta p "
                                    + "LEFT JOIN FETCH p.opciones op "
                                    + "LEFT JOIN FETCH op.itemOpcion "
                                    + "WHERE p IN ("
                                    + "SELECT bp.pregunta FROM BloquePregunta bp "
                                    + "WHERE bp.bloqueCuestionario.cuestionario.idCuestionario = :idCuestionario"
                                    + ")",
                            Pregunta.class)
                    .setParameter("idCuestionario", idCuestionario)
                    .getResultList();
        }
        return bloques;
    }
}
