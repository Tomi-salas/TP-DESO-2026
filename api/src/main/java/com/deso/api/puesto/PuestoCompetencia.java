package com.deso.api.puesto;

import com.deso.api.competencia.Competencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "puesto_competencia",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_puesto_competencia",
                columnNames = {"id_puesto", "id_competencia"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PuestoCompetencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_puesto_competencia")
    private Integer idPuestoCompetencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_puesto", nullable = false)
    private Puesto puesto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", nullable = false)
    private Competencia competencia;

    @Column(name = "puntaje_minimo", nullable = false)
    private Double puntajeMinimo;
}
