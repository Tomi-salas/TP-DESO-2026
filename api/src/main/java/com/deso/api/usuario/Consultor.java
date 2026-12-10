package com.deso.api.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "consultor")
@DiscriminatorValue("CONSULTOR")
@PrimaryKeyJoinColumn(name = "id_rol")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Consultor extends Rol {

    @Column(name = "legajo_consultor", nullable = false, unique = true)
    private Integer legajoConsultor;
}
