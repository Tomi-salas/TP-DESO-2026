package com.deso.api.ordenmerito.builder;

import com.deso.api.ordenmerito.dto.LineaOrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.OrdenDeMeritoDTO;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Implementación del Patrón Builder (Creacional) para construir paso a paso un {@link OrdenDeMeritoDTO}
 * clasificando, ordenando por puntaje descendente y numerando el ranking de candidatos (CU28).
 */
public class OrdenDeMeritoBuilder {

    private static final Map<String, Integer> PRIORIDAD_ESTADO_RESTO = Map.of(
            "EN_PROCESO", 1,
            "INCOMPLETO", 2,
            "ACTIVO", 3,
            "SIN_CONTESTAR", 4
    );

    private Integer codigoPuesto;
    private String nombrePuesto;
    private String nombreEmpresa;
    private LocalDate fechaGeneracion = LocalDate.now();
    private String emitidoPor = "CONSULTOR";
    private final List<String> evaluaciones = new ArrayList<>();
    private final List<LineaOrdenDeMeritoDTO> candidatosAprobados = new ArrayList<>();
    private final List<LineaOrdenDeMeritoDTO> candidatosNoAprobados = new ArrayList<>();
    private final List<LineaOrdenDeMeritoDTO> candidatosResto = new ArrayList<>();

    public static OrdenDeMeritoBuilder nuevo() {
        return new OrdenDeMeritoBuilder();
    }

    public OrdenDeMeritoBuilder paraPuesto(
            Integer codigoPuesto, String nombrePuesto, String nombreEmpresa) {
        this.codigoPuesto = codigoPuesto;
        this.nombrePuesto = nombrePuesto;
        this.nombreEmpresa = nombreEmpresa;
        return this;
    }

    public OrdenDeMeritoBuilder conFechaGeneracion(LocalDate fecha) {
        if (fecha != null) {
            this.fechaGeneracion = fecha;
        }
        return this;
    }

    public OrdenDeMeritoBuilder emitidoPor(String usuarioEmisor) {
        if (usuarioEmisor != null && !usuarioEmisor.isBlank()) {
            this.emitidoPor = usuarioEmisor.trim();
        }
        return this;
    }

    public OrdenDeMeritoBuilder agregarEvaluacion(String etiquetaEvaluacion) {
        if (etiquetaEvaluacion != null && !etiquetaEvaluacion.isBlank()) {
            this.evaluaciones.add(etiquetaEvaluacion);
        }
        return this;
    }

    public OrdenDeMeritoBuilder agregarCandidatoCompleto(
            LineaOrdenDeMeritoDTO linea, boolean aprobado) {
        if (linea == null) {
            return this;
        }
        linea.setAprobado(aprobado);
        linea.setEstadoFinal(aprobado ? "APROBADO" : "NO APROBADO");
        if (aprobado) {
            candidatosAprobados.add(linea);
        } else {
            candidatosNoAprobados.add(linea);
        }
        return this;
    }

    public OrdenDeMeritoBuilder agregarCandidatoResto(LineaOrdenDeMeritoDTO linea) {
        if (linea == null) {
            return this;
        }
        linea.setPuntajeFinal(null);
        linea.setPosicionRanking(null);
        linea.setAprobado(false);
        candidatosResto.add(linea);
        return this;
    }

    public OrdenDeMeritoDTO build() {
        Comparator<LineaOrdenDeMeritoDTO> comparadorPuntaje = Comparator
                .comparing(
                        LineaOrdenDeMeritoDTO::getPuntajeFinal,
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(
                        LineaOrdenDeMeritoDTO::getAccesos,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(
                        LineaOrdenDeMeritoDTO::getApellidoCandidato,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(
                        LineaOrdenDeMeritoDTO::getNombreCandidato,
                        Comparator.nullsLast(Comparator.naturalOrder()));

        List<LineaOrdenDeMeritoDTO> aprobadosOrdenados = new ArrayList<>(candidatosAprobados);
        aprobadosOrdenados.sort(comparadorPuntaje);
        for (int i = 0; i < aprobadosOrdenados.size(); i++) {
            aprobadosOrdenados.get(i).setPosicionRanking(i + 1);
        }

        List<LineaOrdenDeMeritoDTO> noAprobadosOrdenados = new ArrayList<>(candidatosNoAprobados);
        noAprobadosOrdenados.sort(comparadorPuntaje);
        for (int i = 0; i < noAprobadosOrdenados.size(); i++) {
            noAprobadosOrdenados.get(i).setPosicionRanking(i + 1);
        }

        List<LineaOrdenDeMeritoDTO> restoOrdenado = new ArrayList<>(candidatosResto);
        restoOrdenado.sort(Comparator
                .comparing((LineaOrdenDeMeritoDTO l) ->
                        PRIORIDAD_ESTADO_RESTO.getOrDefault(l.getEstadoFinal(), 99))
                .thenComparing(
                        LineaOrdenDeMeritoDTO::getApellidoCandidato,
                        Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(
                        LineaOrdenDeMeritoDTO::getNombreCandidato,
                        Comparator.nullsLast(Comparator.naturalOrder())));

        List<LineaOrdenDeMeritoDTO> todasLasLineas = new ArrayList<>();
        todasLasLineas.addAll(aprobadosOrdenados);
        todasLasLineas.addAll(noAprobadosOrdenados);
        todasLasLineas.addAll(restoOrdenado);

        return OrdenDeMeritoDTO.builder()
                .codigoPuesto(codigoPuesto)
                .nombrePuesto(nombrePuesto)
                .nombreEmpresa(nombreEmpresa)
                .fechaGeneracion(fechaGeneracion)
                .emitidoPor(emitidoPor)
                .cantidadPostulantes(todasLasLineas.size())
                .evaluaciones(List.copyOf(evaluaciones))
                .aprobados(aprobadosOrdenados)
                .noAprobados(noAprobadosOrdenados)
                .resto(restoOrdenado)
                .lineasRanking(todasLasLineas)
                .build();
    }
}
