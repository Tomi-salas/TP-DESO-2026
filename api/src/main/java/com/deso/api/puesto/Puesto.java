package com.deso.api.puesto;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "puesto")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Puesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_puesto")
    private Integer idPuesto;

    @Column(name = "codigo", nullable = false, unique = true)
    private Integer codigo;

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    @Column(name = "nombre_empresa", nullable = false, length = 100)
    private String nombreEmpresa;

    @Column(name = "descripcion", nullable = false, length = 500)
    private String descripcion;

    @Column(name = "esta_activo", nullable = false)
    private Boolean estaActivo = true;

    @OneToMany(mappedBy = "puesto", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PuestoCompetencia> competencias = new ArrayList<>();

    public void agregarCompetencia(PuestoCompetencia puestoCompetencia) {
        competencias.add(puestoCompetencia);
        puestoCompetencia.setPuesto(this);
    }

    public void quitarCompetencia(PuestoCompetencia puestoCompetencia) {
        competencias.remove(puestoCompetencia);
        puestoCompetencia.setPuesto(null);
    }

    public void limpiarCompetencias() {
        competencias.forEach(pc -> pc.setPuesto(null));
        competencias.clear();
    }
}
