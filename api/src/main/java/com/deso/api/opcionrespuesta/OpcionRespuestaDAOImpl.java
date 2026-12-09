package com.deso.api.opcionrespuesta;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class OpcionRespuestaDAOImpl implements IOpcionRespuestaDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public OpcionRespuesta guardar(OpcionRespuesta opcionRespuesta) {
        entityManager.persist(opcionRespuesta);
        return opcionRespuesta;
    }

    @Override
    public OpcionRespuesta modificar(OpcionRespuesta opcionRespuesta) {
        return entityManager.merge(opcionRespuesta);
    }

    @Override
    public void eliminar(Integer idOpcionRespuesta) {
        OpcionRespuesta opcion = entityManager.find(OpcionRespuesta.class, idOpcionRespuesta);
        if (opcion != null) {
            opcion.setEstaActiva(false);
            entityManager.merge(opcion);
        }
    }

    @Override
    public Optional<OpcionRespuesta> buscarPorId(Integer idOpcionRespuesta) {
        List<OpcionRespuesta> resultados = entityManager.createQuery(
                        "SELECT DISTINCT o FROM OpcionRespuesta o "
                                + "LEFT JOIN FETCH o.items "
                                + "WHERE o.idOpcionRespuesta = :id",
                        OpcionRespuesta.class)
                .setParameter("id", idOpcionRespuesta)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<OpcionRespuesta> buscarPorNombre(String nombre) {
        String filtro = (nombre == null) ? "" : nombre.trim().toLowerCase();
        return entityManager.createQuery(
                        "SELECT DISTINCT o FROM OpcionRespuesta o "
                                + "LEFT JOIN FETCH o.items "
                                + "WHERE o.estaActiva = true "
                                + "AND LOWER(o.nombre) LIKE :filtro "
                                + "ORDER BY o.nombre ASC",
                        OpcionRespuesta.class)
                .setParameter("filtro", "%" + filtro + "%")
                .getResultList();
    }

    @Override
    public boolean existeNombreActivo(String nombre, Integer codigoAExcluir) {
        if (nombre == null || nombre.isBlank()) {
            return false;
        }
        String nombreNormalizado = nombre.trim().toLowerCase();
        String jpql = "SELECT COUNT(c) FROM Competencia c "
                + "WHERE c.estaActivo = true "
                + "AND LOWER(c.nombre) = :nombre";
        if (codigoAExcluir != null) {
            jpql += " AND c.codigo <> :codigoAExcluir";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("nombre", nombreNormalizado);
        if (codigoAExcluir != null) {
            query.setParameter("codigoAExcluir", codigoAExcluir);
        }

        return query.getSingleResult() > 0;
    }
}