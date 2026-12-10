package com.deso.api.configuracion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "configuracion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionSistema {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_configuracion")
    private Integer idConfiguracion;

    @Column(name = "tiempo_maximo_cuestionario_minutos", nullable = false)
    private Integer tiempoMaximoCuestionarioMinutos;

    @Column(name = "accesos_permitidos", nullable = false)
    private Integer accesosPermitidos;

    @Column(name = "tiempo_maximo_activo_horas", nullable = false)
    private Integer tiempoMaximoActivoHoras;

    @Column(name = "preguntas_por_bloque", nullable = false)
    private Integer preguntasPorBloque;

    @Column(name = "texto_instrucciones", nullable = false, columnDefinition = "TEXT")
    private String textoInstrucciones;
}
