package com.deso.api.cuestionario;

import com.deso.api.configuracion.ConfiguracionSistema;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CuestionarioDAOImpl implements ICuestionarioDAO {

    private static final String SELECT_BASE_CON_GRAFO =
            "SELECT DISTINCT c FROM Cuestionario c "
                    + "JOIN FETCH c.candidato cand "
                    + "JOIN FETCH cand.usuario "
                    + "JOIN FETCH c.evaluacion e "
                    + "JOIN FETCH e.puesto p "
                    + "LEFT JOIN FETCH p.competencias pc "
                    + "LEFT JOIN FETCH pc.competencia ";

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Cuestionario guardar(Cuestionario cuestionario) {
        entityManager.persist(cuestionario);
        return cuestionario;
    }

    @Override
    public Cuestionario modificar(Cuestionario cuestionario) {
        return entityManager.merge(cuestionario);
    }

    @Override
    public Optional<Cuestionario> buscarPorId(Integer idCuestionario) {
        if (idCuestionario == null) {
            return Optional.empty();
        }
        List<Cuestionario> resultados = entityManager.createQuery(
                        SELECT_BASE_CON_GRAFO + "WHERE c.idCuestionario = :idCuestionario",
                        Cuestionario.class)
                .setParameter("idCuestionario", idCuestionario)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Cuestionario> buscarActivoPorCandidato(Integer legajo) {
        if (legajo == null) {
            return Optional.empty();
        }
        List<Cuestionario> resultados = entityManager.createQuery(
                        SELECT_BASE_CON_GRAFO
                                + "WHERE cand.legajoCandidato = :legajo "
                                + "AND c.estado IN (:estados) "
                                + "ORDER BY c.idCuestionario DESC",
                        Cuestionario.class)
                .setParameter("legajo", legajo)
                .setParameter(
                        "estados",
                        List.of(EstadoCuestionario.ACTIVO, EstadoCuestionario.EN_PROCESO))
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Cuestionario> buscarPorEstado(EstadoCuestionario estado) {
        if (estado == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        SELECT_BASE_CON_GRAFO
                                + "WHERE c.estado = :estado "
                                + "ORDER BY c.idCuestionario ASC",
                        Cuestionario.class)
                .setParameter("estado", estado)
                .getResultList();
    }

    @Override
    public List<Cuestionario> buscarVencidos() {
        LocalDateTime ahora = LocalDateTime.now();
        return buscarPorEstado(EstadoCuestionario.EN_PROCESO).stream()
                .filter(c -> c.getFechaHoraInicio() != null
                        && c.getTiempoMaximoMinutos() != null
                        && ahora.isAfter(c.getFechaHoraInicio().plusMinutes(c.getTiempoMaximoMinutos())))
                .toList();
    }

    @Override
    public List<Cuestionario> buscarSinContestar() {
        int maxHorasActivo = entityManager.createQuery(
                        "SELECT cfg FROM ConfiguracionSistema cfg ORDER BY cfg.idConfiguracion ASC",
                        ConfiguracionSistema.class)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .map(ConfiguracionSistema::getTiempoMaximoActivoHoras)
                .orElse(72);

        LocalDateTime ahora = LocalDateTime.now();
        return buscarPorEstado(EstadoCuestionario.ACTIVO).stream()
                .filter(c -> c.getFechaCreacion() != null
                        && c.getHoraCreacion() != null
                        && ahora.isAfter(
                                LocalDateTime.of(c.getFechaCreacion(), c.getHoraCreacion())
                                        .plusHours(maxHorasActivo)))
                .toList();
    }

    @Override
    public List<Cuestionario> buscarPorEvaluacion(Integer idEvaluacion) {
        if (idEvaluacion == null) {
            return List.of();
        }
        return entityManager.createQuery(
                        SELECT_BASE_CON_GRAFO
                                + "WHERE e.idEvaluacion = :idEvaluacion "
                                + "ORDER BY c.idCuestionario ASC",
                        Cuestionario.class)
                .setParameter("idEvaluacion", idEvaluacion)
                .getResultList();
    }

    @Override
    public boolean existsByClaveAcceso(String claveAcceso) {
        if (claveAcceso == null || claveAcceso.isBlank()) {
            return false;
        }
        Long cantidad = entityManager.createQuery(
                        "SELECT COUNT(c) FROM Cuestionario c WHERE c.claveAcceso = :clave",
                        Long.class)
                .setParameter("clave", claveAcceso.trim())
                .getSingleResult();
        return cantidad > 0;
    }
}
