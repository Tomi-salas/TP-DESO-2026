package com.deso.api.usuario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
        name = "usuario",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_usuario_documento",
                columnNames = {"tipo_documento", "nro_documento"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer idUsuario;

    @Column(name = "nombre_usuario", unique = true, length = 30)
    private String nombreUsuario;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 100)
    private String apellido;

    @Column(name = "tipo_documento", nullable = false, length = 10)
    private String tipoDocumento;

    @Column(name = "nro_documento", nullable = false, length = 20)
    private String nroDocumento;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "genero", length = 1)
    private Character genero;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "nacionalidad", length = 80)
    private String nacionalidad;

    @Column(name = "escolaridad", length = 100)
    private String escolaridad;

    @OneToMany(mappedBy = "usuario", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Rol> roles = new ArrayList<>();

    public void agregarRol(Rol rol) {
        roles.add(rol);
        rol.setUsuario(this);
    }

    public List<Rol> obtenerRolesActivos() {
        return roles.stream()
                .filter(rol -> Boolean.TRUE.equals(rol.getEstaActivo()))
                .toList();
    }

    public Optional<Consultor> obtenerRolConsultorActivo() {
        return roles.stream()
                .filter(rol -> Boolean.TRUE.equals(rol.getEstaActivo()))
                .filter(Consultor.class::isInstance)
                .map(Consultor.class::cast)
                .findFirst();
    }

    public Optional<Candidato> obtenerRolCandidatoActivo() {
        return roles.stream()
                .filter(rol -> Boolean.TRUE.equals(rol.getEstaActivo()))
                .filter(Candidato.class::isInstance)
                .map(Candidato.class::cast)
                .findFirst();
    }
}
