package com.deso.api.pregunta;

import com.deso.api.factor.Factor;
import com.deso.api.opcionrespuesta.OpcionRespuesta;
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
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "pregunta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Pregunta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pregunta")
    private Integer idPregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_factor", nullable = false)
    private Factor factor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_opcion_respuesta", nullable = false)
    private OpcionRespuesta opcionRespuesta;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "pregunta", nullable = false, length = 500)
    private String pregunta;

    @Column(name = "descripcion", length = 500)
    private String descripcion;

    @Column(name = "esta_activa", nullable = false)
    private Boolean estaActiva = true;

    @OneToMany(mappedBy = "pregunta", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Opcion> opciones = new ArrayList<>();

    public void agregarOpcion(Opcion opcion) {
        opciones.add(opcion);
        opcion.setPregunta(this);
    }

    public List<Opcion> obtenerOpcionesActivas() {
        return opciones.stream()
                .filter(op -> Boolean.TRUE.equals(op.getEstaActiva()))
                .sorted(Comparator.comparing(
                        op -> op.getItemOpcion() != null
                                ? op.getItemOpcion().getOrdenVisualizacion()
                                : Integer.MAX_VALUE))
                .toList();
    }
}
