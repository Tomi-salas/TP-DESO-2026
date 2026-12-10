package com.deso.api.cuestionario;

import com.deso.api.evaluacion.Evaluacion;
import com.deso.api.usuario.Candidato;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "cuestionario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Cuestionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cuestionario")
    private Integer idCuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_evaluacion", nullable = false)
    private Evaluacion evaluacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_candidato", nullable = false)
    private Candidato candidato;

    @Column(name = "clave_acceso", nullable = false, unique = true, length = 8)
    private String claveAcceso;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoCuestionario estado = EstadoCuestionario.ACTIVO;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDate fechaCreacion;

    @Column(name = "hora_creacion", nullable = false)
    private LocalTime horaCreacion;

    @Column(name = "fecha_finalizacion")
    private LocalDate fechaFinalizacion;

    @Column(name = "hora_finalizacion")
    private LocalTime horaFinalizacion;

    @Column(name = "fecha_hora_inicio")
    private LocalDateTime fechaHoraInicio;

    @Column(name = "fecha_hora_ultimo_ingreso")
    private LocalDateTime fechaHoraUltimoIngreso;

    @Column(name = "fecha_hora_cambio_estado")
    private LocalDateTime fechaHoraCambioEstado;

    @Column(name = "cantidad_accesos", nullable = false)
    private Integer cantidadAccesos = 0;

    @Column(name = "accesos_permitidos", nullable = false)
    private Integer accesosPermitidos;

    @Column(name = "tiempo_maximo_minutos", nullable = false)
    private Integer tiempoMaximoMinutos;

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numeroBloque ASC")
    private List<BloqueCuestionario> bloques = new ArrayList<>();

    public void agregarBloque(BloqueCuestionario bloque) {
        bloques.add(bloque);
        bloque.setCuestionario(this);
    }
}
