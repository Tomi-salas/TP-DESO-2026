package com.deso.api.usuario;

import java.util.Optional;

public interface IUsuarioDAO {

    Usuario guardar(Usuario usuario);

    Usuario modificar(Usuario usuario);

    Usuario save(Usuario usuario);

    Optional<Usuario> buscarPorId(Integer idUsuario);

    Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario);

    Optional<Usuario> buscarPorDocumento(String tipoDoc, String nroDoc);
}
