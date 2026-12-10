package com.deso.api.cuestionario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class ResultadoFactorDAOImpl implements IResultadoFactorDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public ResultadoFactor guardar(ResultadoFactor resultado) {
        entityManager.persist(resultado);
        return resultado;
    }

    @Override
    public List<ResultadoFactor> buscarPorCuestionario(Integer idCuestionario) {
        if (idCuestionario == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        "SELECT rf FROM ResultadoFactor rf "
                                + "JOIN FETCH rf.factor f "
                                + "JOIN FETCH f.competencia "
                                + "WHERE rf.cuestionario.idCuestionario = :idCuestionario "
                                + "ORDER BY f.codigo ASC",
                        ResultadoFactor.class)
                .setParameter("idCuestionario", idCuestionario)
                .getResultList();
    }
}
