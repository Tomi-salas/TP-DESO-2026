package com.deso.api.configuracion;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class ConfiguracionDAOImpl implements IConfiguracionDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<ConfiguracionSistema> obtener() {
        List<ConfiguracionSistema> resultados = entityManager.createQuery(
                        "SELECT c FROM ConfiguracionSistema c ORDER BY c.idConfiguracion ASC",
                        ConfiguracionSistema.class)
                .setMaxResults(1)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public ConfiguracionSistema guardar(ConfiguracionSistema configuracion) {
        entityManager.persist(configuracion);
        return configuracion;
    }

    @Override
    public ConfiguracionSistema modificar(ConfiguracionSistema configuracion) {
        return entityManager.merge(configuracion);
    }
}
