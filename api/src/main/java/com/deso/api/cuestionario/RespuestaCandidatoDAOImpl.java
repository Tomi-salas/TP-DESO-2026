package com.deso.api.cuestionario;

import com.deso.api.pregunta.Pregunta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class RespuestaCandidatoDAOImpl implements IRespuestaCandidatoDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public RespuestaCandidato guardar(RespuestaCandidato respuesta) {
        if (respuesta.getBloquePregunta() != null) {
            respuesta.getBloquePregunta().setRespuesta(respuesta);
        }
        entityManager.persist(respuesta);
        return respuesta;
    }

    @Override
    public List<RespuestaCandidato> buscarPorCuestionario(Integer idCuestionario) {
        if (idCuestionario == null) {
            return List.of();
        }
        List<RespuestaCandidato> respuestas = entityManager.createQuery(
                        "SELECT rc FROM RespuestaCandidato rc "
                                + "JOIN FETCH rc.opcion op "
                                + "JOIN FETCH op.itemOpcion "
                                + "JOIN FETCH rc.bloquePregunta bp "
                                + "JOIN FETCH bp.bloqueCuestionario bc "
                                + "JOIN FETCH bp.pregunta p "
                                + "JOIN FETCH p.factor f "
                                + "JOIN FETCH f.competencia "
                                + "WHERE bc.cuestionario.idCuestionario = :idCuestionario "
                                + "ORDER BY bc.numeroBloque ASC, bp.orden ASC",
                        RespuestaCandidato.class)
                .setParameter("idCuestionario", idCuestionario)
                .getResultList();

        if (!respuestas.isEmpty()) {
            entityManager.createQuery(
                            "SELECT DISTINCT p FROM Pregunta p "
                                    + "LEFT JOIN FETCH p.opciones op "
                                    + "LEFT JOIN FETCH op.itemOpcion "
                                    + "WHERE p IN ("
                                    + "SELECT rc2.bloquePregunta.pregunta FROM RespuestaCandidato rc2 "
                                    + "WHERE rc2.bloquePregunta.bloqueCuestionario.cuestionario.idCuestionario = :idCuestionario"
                                    + ")",
                            Pregunta.class)
                    .setParameter("idCuestionario", idCuestionario)
                    .getResultList();
        }
        return respuestas;
    }
}
