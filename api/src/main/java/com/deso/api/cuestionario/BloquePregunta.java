package com.deso.api.cuestionario;

import com.deso.api.pregunta.Pregunta;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "bloque_pregunta",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_bloque_pregunta",
                columnNames = {"id_bloque_cuestionario", "id_pregunta"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BloquePregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bloque_pregunta")
    private Integer idBloquePregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bloque_cuestionario", nullable = false)
    private BloqueCuestionario bloqueCuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_pregunta", nullable = false)
    private Pregunta pregunta;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @OneToOne(
            mappedBy = "bloquePregunta",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private RespuestaCandidato respuesta;
}
