package com.deso.api.configuracion;

import java.util.Optional;

public interface IConfiguracionDAO {

    Optional<ConfiguracionSistema> obtener();

    ConfiguracionSistema guardar(ConfiguracionSistema configuracion);

    ConfiguracionSistema modificar(ConfiguracionSistema configuracion);
}
