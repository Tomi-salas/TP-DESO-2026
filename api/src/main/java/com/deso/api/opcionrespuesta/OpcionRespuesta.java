package com.deso.api.opcionrespuesta;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "opcion_respuesta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OpcionRespuesta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_opcion_respuesta")
    private Integer idOpcionRespuesta;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "descripcion", nullable = false, length = 500)
    private String descripcion;

    @Column(name = "esta_activa", nullable = false)
    private Boolean estaActiva = true;

    @OneToMany(mappedBy = "opcionRespuesta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordenVisualizacion ASC")
    private List<ItemOpcion> items = new ArrayList<>();

    public void agregarItem(ItemOpcion item) {
        items.add(item);
        item.setOpcionRespuesta(this);
    }

    public void quitarItem(ItemOpcion item) {
        items.remove(item);
        item.setOpcionRespuesta(null);
    }
}