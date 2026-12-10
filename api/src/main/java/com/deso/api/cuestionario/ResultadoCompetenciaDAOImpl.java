package com.deso.api.cuestionario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class ResultadoCompetenciaDAOImpl implements IResultadoCompetenciaDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public ResultadoCompetencia guardar(ResultadoCompetencia resultado) {
        entityManager.persist(resultado);
        return resultado;
    }

    @Override
    public List<ResultadoCompetencia> buscarPorCuestionario(Integer idCuestionario) {
        if (idCuestionario == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        "SELECT rc FROM ResultadoCompetencia rc "
                                + "JOIN FETCH rc.competencia c "
                                + "WHERE rc.cuestionario.idCuestionario = :idCuestionario "
                                + "ORDER BY c.codigo ASC",
                        ResultadoCompetencia.class)
                .setParameter("idCuestionario", idCuestionario)
                .getResultList();
    }
}
