package com.deso.api.usuario;

public interface IAdaptadorLDAP {
    boolean autenticar(String nombreUsuario, String contrasena);
}