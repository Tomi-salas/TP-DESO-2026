package com.deso.api.auditoria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RegistroEjecucionProcesoDAOImpl implements IRegistroEjecucionProcesoDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public RegistroEjecucionProceso guardar(RegistroEjecucionProceso registro) {
        entityManager.persist(registro);
        return registro;
    }

    @Override
    public Optional<RegistroEjecucionProceso> buscarPorId(Integer idRegistro) {
        if (idRegistro == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(entityManager.find(RegistroEjecucionProceso.class, idRegistro));
    }

    @Override
    public List<RegistroEjecucionProceso> listarTodos() {
        return entityManager.createQuery(
                        "SELECT r FROM RegistroEjecucionProceso r "
                                + "ORDER BY r.fecha DESC, r.hora DESC, r.idRegistro DESC",
                        RegistroEjecucionProceso.class)
                .getResultList();
    }
}
