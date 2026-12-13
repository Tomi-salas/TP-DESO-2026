package com.deso.api.usuario.adapter;

import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class AdaptadorLDAPImpl implements IAdaptadorLDAP {

    private static final Map<String, String> CREDENCIALES_VALIDAS = Map.of(
            "ADMIN", "admin123",
            "CONSULTOR1", "consultor123"
    );

    @Override
    public boolean autenticar(String nombreUsuario, String contrasena) {
        if (nombreUsuario == null || contrasena == null) {
            return false;
        }
        String esperada = CREDENCIALES_VALIDAS.get(nombreUsuario.trim().toUpperCase());
        return esperada != null && esperada.equals(contrasena);
    }
}