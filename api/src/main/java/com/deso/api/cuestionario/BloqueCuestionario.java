package com.deso.api.cuestionario;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "bloque_cuestionario",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_bloque_cuestionario_nro",
                columnNames = {"id_cuestionario", "numero_bloque"}
        )
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BloqueCuestionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_bloque_cuestionario")
    private Integer idBloqueCuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cuestionario", nullable = false)
    private Cuestionario cuestionario;

    @Column(name = "numero_bloque", nullable = false)
    private Integer numeroBloque;

    @Column(name = "esta_completo", nullable = false)
    private Boolean estaCompleto = false;

    @OneToMany(mappedBy = "bloqueCuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<BloquePregunta> preguntas = new ArrayList<>();

    public void agregarPregunta(BloquePregunta bloquePregunta) {
        preguntas.add(bloquePregunta);
        bloquePregunta.setBloqueCuestionario(this);
    }

    public int getCantidadPreguntas() {
        return preguntas.size();
    }

    public boolean validarBloqueRespondido() {
        return !preguntas.isEmpty()
                && preguntas.stream().allMatch(bp -> bp.getRespuesta() != null);
    }
}
