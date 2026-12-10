package com.deso.api.auditoria;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RegistroAuditoriaDAOImpl implements IRegistroAuditoriaDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public RegistroAuditoria guardar(RegistroAuditoria registro) {
        entityManager.persist(registro);
        return registro;
    }

    @Override
    public Optional<RegistroAuditoria> buscarPorId(Integer idRegistro) {
        if (idRegistro == null) {
            return Optional.empty();
        }
        List<RegistroAuditoria> resultados = entityManager.createQuery(
                        "SELECT r FROM RegistroAuditoria r "
                                + "JOIN FETCH r.usuario "
                                + "WHERE r.idRegistro = :idRegistro",
                        RegistroAuditoria.class)
                .setParameter("idRegistro", idRegistro)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<RegistroAuditoria> listarTodos() {
        return entityManager.createQuery(
                        "SELECT r FROM RegistroAuditoria r "
                                + "JOIN FETCH r.usuario "
                                + "ORDER BY r.fecha DESC, r.hora DESC, r.idRegistro DESC",
                        RegistroAuditoria.class)
                .getResultList();
    }
}
