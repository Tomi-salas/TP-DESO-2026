package com.deso.api.cuestionario;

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
        name = "resultado_competencia",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_resultado_competencia",
                columnNames = {"id_cuestionario", "id_competencia"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoCompetencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_resultado_competencia")
    private Integer idResultadoCompetencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cuestionario", nullable = false)
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_competencia", nullable = false)
    private Competencia competencia;

    @Column(name = "puntaje_obtenido", nullable = false)
    private Double puntajeObtenido;
}
