package com.deso.api.usuario;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioDAOImpl implements IUsuarioDAO {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Usuario guardar(Usuario usuario) {
        entityManager.persist(usuario);
        return usuario;
    }

    @Override
    public Usuario modificar(Usuario usuario) {
        return entityManager.merge(usuario);
    }

    @Override
    public Usuario save(Usuario usuario) {
        if (usuario.getIdUsuario() == null) {
            entityManager.persist(usuario);
            return usuario;
        }
        return entityManager.merge(usuario);
    }

    @Override
    public Optional<Usuario> buscarPorId(Integer idUsuario) {
        if (idUsuario == null) {
            return Optional.empty();
        }
        List<Usuario> resultados = entityManager.createQuery(
                        "SELECT DISTINCT u FROM Usuario u "
                                + "LEFT JOIN FETCH u.roles "
                                + "WHERE u.idUsuario = :idUsuario",
                        Usuario.class)
                .setParameter("idUsuario", idUsuario)
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            return Optional.empty();
        }
        List<Usuario> resultados = entityManager.createQuery(
                        "SELECT DISTINCT u FROM Usuario u "
                                + "LEFT JOIN FETCH u.roles "
                                + "WHERE LOWER(u.nombreUsuario) = :nombreUsuario",
                        Usuario.class)
                .setParameter("nombreUsuario", nombreUsuario.trim().toLowerCase())
                .getResultList();
        return resultados.stream().findFirst();
    }

    @Override
    public Optional<Usuario> buscarPorDocumento(String tipoDoc, String nroDoc) {
        if (tipoDoc == null || tipoDoc.isBlank() || nroDoc == null || nroDoc.isBlank()) {
            return Optional.empty();
        }
        List<Usuario> resultados = entityManager.createQuery(
                        "SELECT DISTINCT u FROM Usuario u "
                                + "LEFT JOIN FETCH u.roles "
                                + "WHERE LOWER(u.tipoDocumento) = :tipoDoc "
                                + "AND LOWER(u.nroDocumento) = :nroDoc",
                        Usuario.class)
                .setParameter("tipoDoc", tipoDoc.trim().toLowerCase())
                .setParameter("nroDoc", nroDoc.trim().toLowerCase())
                .getResultList();
        return resultados.stream().findFirst();
    }
}
