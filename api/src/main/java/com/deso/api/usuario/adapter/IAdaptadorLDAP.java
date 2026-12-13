package com.deso.api.usuario.adapter;

public interface IAdaptadorLDAP {
    boolean autenticar(String nombreUsuario, String contrasena);
}