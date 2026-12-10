package com.deso.api.evaluacion;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class EvaluacionDAOImpl implements IEvaluacionDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Evaluacion guardar(Evaluacion evaluacion) {
        entityManager.persist(evaluacion);
        return evaluacion;
    }

    @Override
    public Evaluacion modificar(Evaluacion evaluacion) {
        return entityManager.merge(evaluacion);
    }

    @Override
    public Optional<Evaluacion> buscarPorId(Integer idEvaluacion) {
        if (idEvaluacion == null) {
            return Optional.empty();
        }
        List<Evaluacion> resultados = entityManager.createQuery(
                        "SELECT DISTINCT e FROM Evaluacion e "
                                + "JOIN FETCH e.puesto "
                                + "LEFT JOIN FETCH e.cuestionarios c "
                                + "LEFT JOIN FETCH c.candidato cand "
                                + "LEFT JOIN FETCH cand.usuario "
                                + "WHERE e.idEvaluacion = :idEvaluacion",
                        Evaluacion.class)
                .setParameter("idEvaluacion", idEvaluacion)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Evaluacion> buscarPorPuesto(Integer codigoPuesto) {
        if (codigoPuesto == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        "SELECT DISTINCT e FROM Evaluacion e "
                                + "JOIN FETCH e.puesto p "
                                + "LEFT JOIN FETCH e.cuestionarios c "
                                + "LEFT JOIN FETCH c.candidato cand "
                                + "LEFT JOIN FETCH cand.usuario "
                                + "WHERE p.codigo = :codigoPuesto "
                                + "ORDER BY e.nroEvaluacion ASC",
                        Evaluacion.class)
                .setParameter("codigoPuesto", codigoPuesto)
                .getResultList();
    }
}
