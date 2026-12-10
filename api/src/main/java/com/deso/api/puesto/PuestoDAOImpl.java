package com.deso.api.puesto;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class PuestoDAOImpl implements IPuestoDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Puesto guardar(Puesto puesto) {
        entityManager.persist(puesto);
        return puesto;
    }

    @Override
    public Puesto modificar(Puesto puesto) {
        return entityManager.merge(puesto);
    }

    @Override
    public void eliminar(Integer codigo) {
        buscarPorCodigo(codigo).ifPresent(puesto -> {
            puesto.setEstaActivo(false);
            entityManager.merge(puesto);
        });
    }

    @Override
    public void eliminarPorId(Integer idPuesto) {
        if (idPuesto == null) {
            return;
        }
        Puesto puesto = entityManager.find(Puesto.class, idPuesto);
        if (puesto != null) {
            puesto.setEstaActivo(false);
            entityManager.merge(puesto);
        }
    }

    @Override
    public Optional<Puesto> buscarPorId(Integer idPuesto) {
        if (idPuesto == null) {
            return Optional.empty();
        }
        List<Puesto> resultados = entityManager.createQuery(
                        "SELECT DISTINCT p FROM Puesto p "
                                + "LEFT JOIN FETCH p.competencias pc "
                                + "LEFT JOIN FETCH pc.competencia "
                                + "WHERE p.idPuesto = :idPuesto",
                        Puesto.class)
                .setParameter("idPuesto", idPuesto)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Puesto> buscarPorCodigo(Integer codigo) {
        if (codigo == null) {
            return Optional.empty();
        }
        List<Puesto> resultados = entityManager.createQuery(
                        "SELECT DISTINCT p FROM Puesto p "
                                + "LEFT JOIN FETCH p.competencias pc "
                                + "LEFT JOIN FETCH pc.competencia "
                                + "WHERE p.codigo = :codigo",
                        Puesto.class)
                .setParameter("codigo", codigo)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public List<Puesto> buscarPorFiltros(String codigo, String nombre, String empresa) {
        String filtroCodigo = (codigo == null) ? "" : codigo.trim().toLowerCase();
        String filtroNombre = (nombre == null) ? "" : nombre.trim().toLowerCase();
        String filtroEmpresa = (empresa == null) ? "" : empresa.trim().toLowerCase();

        return entityManager.createQuery(
                        "SELECT DISTINCT p FROM Puesto p "
                                + "LEFT JOIN FETCH p.competencias pc "
                                + "LEFT JOIN FETCH pc.competencia "
                                + "WHERE p.estaActivo = true "
                                + "AND LOWER(CAST(p.codigo AS string)) LIKE :filtroCodigo "
                                + "AND LOWER(p.nombre) LIKE :filtroNombre "
                                + "AND LOWER(p.nombreEmpresa) LIKE :filtroEmpresa "
                                + "ORDER BY p.codigo ASC",
                        Puesto.class)
                .setParameter("filtroCodigo", "%" + filtroCodigo + "%")
                .setParameter("filtroNombre", "%" + filtroNombre + "%")
                .setParameter("filtroEmpresa", "%" + filtroEmpresa + "%")
                .getResultList();
    }

    @Override
    public List<String> buscarEmpresasActivas() {
        return entityManager.createQuery(
                        "SELECT DISTINCT p.nombreEmpresa FROM Puesto p "
                                + "WHERE p.estaActivo = true "
                                + "ORDER BY p.nombreEmpresa ASC",
                        String.class)
                .getResultList();
    }

    @Override
    public boolean existeNombreActivoEnEmpresa(
            String nombre, String empresa, Integer codigoAExcluir) {
        if (nombre == null || nombre.isBlank() || empresa == null || empresa.isBlank()) {
            return false;
        }
        String jpql = "SELECT COUNT(p) FROM Puesto p "
                + "WHERE p.estaActivo = true "
                + "AND LOWER(p.nombre) = :nombre "
                + "AND LOWER(p.nombreEmpresa) = :empresa";
        if (codigoAExcluir != null) {
            jpql += " AND p.codigo <> :codigoAExcluir";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("nombre", nombre.trim().toLowerCase())
                .setParameter("empresa", empresa.trim().toLowerCase());
        if (codigoAExcluir != null) {
            query.setParameter("codigoAExcluir", codigoAExcluir);
        }

        return query.getSingleResult() > 0;
    }

    @Override
    public long contarEvaluaciones(Integer codigo) {
        if (codigo == null) {
            return 0L;
        }
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM evaluacion e "
                                + "JOIN puesto p ON p.id_puesto = e.id_puesto "
                                + "WHERE p.codigo = :codigo")
                .setParameter("codigo", codigo)
                .getSingleResult();
        return count.longValue();
    }

    @Override
    public long contarCuestionarios(Integer codigo) {
        if (codigo == null) {
            return 0L;
        }
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM cuestionario c "
                                + "JOIN evaluacion e ON e.id_evaluacion = c.id_evaluacion "
                                + "JOIN puesto p ON p.id_puesto = e.id_puesto "
                                + "WHERE p.codigo = :codigo")
                .setParameter("codigo", codigo)
                .getSingleResult();
        return count.longValue();
    }

    @Override
    public long contarCuestionariosPendientes(Integer codigo) {
        if (codigo == null) {
            return 0L;
        }
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM cuestionario c "
                                + "JOIN evaluacion e ON e.id_evaluacion = c.id_evaluacion "
                                + "JOIN puesto p ON p.id_puesto = e.id_puesto "
                                + "WHERE p.codigo = :codigo "
                                + "AND c.estado IN ('ACTIVO', 'EN_PROCESO')")
                .setParameter("codigo", codigo)
                .getSingleResult();
        return count.longValue();
    }
}
