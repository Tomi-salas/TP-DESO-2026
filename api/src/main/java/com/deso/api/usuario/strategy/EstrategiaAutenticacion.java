package com.deso.api.usuario.strategy;

import com.deso.api.usuario.TipoDeLogueo;
import com.deso.api.usuario.dto.CredencialesAutenticacion;
import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;

/**
 * Interfaz del patrón Strategy para autenticar usuarios según su {@link TipoDeLogueo}.
 */
public interface EstrategiaAutenticacion {

    /**
     * Indica el tipo de logueo que resuelve esta estrategia.
     *
     * @return tipo de logueo soportado
     */
    TipoDeLogueo obtenerTipo();

    /**
     * Ejecuta la validación de credenciales y construye los datos de sesión del usuario.
     *
     * @param credenciales datos ingresados en la pantalla de ingreso
     * @return información del usuario autenticado y su rol activo
     */
    RespuestaAutenticacionDTO autenticar(CredencialesAutenticacion credenciales);
}