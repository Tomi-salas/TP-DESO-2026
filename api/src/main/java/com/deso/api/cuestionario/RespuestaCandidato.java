package com.deso.api.cuestionario;

import com.deso.api.pregunta.Opcion;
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
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "respuesta_candidato")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RespuestaCandidato {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_respuesta_candidato")
    private Integer idRespuestaCandidato;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_bloque_pregunta", nullable = false, unique = true)
    private BloquePregunta bloquePregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_opcion", nullable = false)
    private Opcion opcion;

    @Column(name = "fecha_hora_respuesta", nullable = false)
    private LocalDateTime fechaHoraRespuesta;
}
