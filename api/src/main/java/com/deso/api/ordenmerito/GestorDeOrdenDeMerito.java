package com.deso.api.ordenmerito;

import com.deso.api.competencia.Competencia;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.cuestionario.IRespuestaCandidatoDAO;
import com.deso.api.cuestionario.IResultadoCompetenciaDAO;
import com.deso.api.cuestionario.RespuestaCandidato;
import com.deso.api.cuestionario.ResultadoCompetencia;
import com.deso.api.cuestionario.builder.CuestionarioBuilder;
import com.deso.api.evaluacion.Evaluacion;
import com.deso.api.evaluacion.IEvaluacionDAO;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.ordenmerito.builder.OrdenDeMeritoBuilder;
import com.deso.api.ordenmerito.dto.EvaluacionDTO;
import com.deso.api.ordenmerito.dto.LineaOrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.OrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.PuestoOrdenMeritoDTO;
import com.deso.api.ordenmerito.reporte.ReporteOrdenDeMerito;
import com.deso.api.pregunta.Opcion;
import com.deso.api.pregunta.Pregunta;
import com.deso.api.puesto.IPuestoDAO;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.IUsuarioDAO;
import com.deso.api.usuario.Usuario;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio del CU28 — Emitir Orden de Mérito.
 * Construye el ranking normalizado en escala 0..100 (Decisión #5) utilizando el Patrón Builder
 * ({@link OrdenDeMeritoBuilder}) y emite el reporte HTML imprimible mediante {@link ReporteOrdenDeMerito}.
 */
@Service
@Transactional(readOnly = true)
public class GestorDeOrdenDeMerito {

    public static final String MSG028_01 = "El puesto seleccionado no posee evaluaciones";
    public static final String MSG_SELECCIONAR_EVALUACION = "Debe seleccionar al menos una evaluación.";

    private final IPuestoDAO puestoDAO;
    private final IEvaluacionDAO evaluacionDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    private final IRespuestaCandidatoDAO respuestaCandidatoDAO;
    private final IUsuarioDAO usuarioDAO;

    public GestorDeOrdenDeMerito(
            IPuestoDAO puestoDAO,
            IEvaluacionDAO evaluacionDAO,
            ICuestionarioDAO cuestionarioDAO,
            IResultadoCompetenciaDAO resultadoCompetenciaDAO,
            IRespuestaCandidatoDAO respuestaCandidatoDAO,
            IUsuarioDAO usuarioDAO) {
        this.puestoDAO = puestoDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.resultadoCompetenciaDAO = resultadoCompetenciaDAO;
        this.respuestaCandidatoDAO = respuestaCandidatoDAO;
        this.usuarioDAO = usuarioDAO;
    }

    /**
     * Pasos 1 a 4 de CU28: lista los puestos activos (todos al abrir según Decisión #2, o filtrados por contiene)
     * indicando cantidad total de candidatos en evaluaciones y cantidad de cuestionarios COMPLETOS.
     */
    public List<PuestoOrdenMeritoDTO> buscarPuestosParaOrdenMerito(
            String codigo, String nombre, String empresa) {
        List<Puesto> puestos = puestoDAO.buscarPorFiltros(codigo, nombre, empresa);
        List<PuestoOrdenMeritoDTO> resultado = new ArrayList<>();

        for (Puesto puesto : puestos) {
            List<Evaluacion> evaluaciones = evaluacionDAO.buscarPorPuesto(puesto.getCodigo());
            List<String> resumenCandidatos = new ArrayList<>();
            List<String> resumenCompletas = new ArrayList<>();

            for (Evaluacion ev : evaluaciones) {
                List<Cuestionario> cuestionarios =
                        cuestionarioDAO.buscarPorEvaluacion(ev.getIdEvaluacion());
                for (Cuestionario c : cuestionarios) {
                    String etiqueta = etiquetaCandidato(c);
                    resumenCandidatos.add(etiqueta);
                    if (c.getEstado() == EstadoCuestionario.COMPLETO) {
                        resumenCompletas.add(etiqueta);
                    }
                }
            }

            resultado.add(PuestoOrdenMeritoDTO.builder()
                    .codigo(puesto.getCodigo())
                    .nombre(puesto.getNombre())
                    .nombreEmpresa(puesto.getNombreEmpresa())
                    .cantidadCandidatos(resumenCandidatos.size())
                    .cantidadEvaluacionesCompletas(resumenCompletas.size())
                    .candidatos(resumenCandidatos)
                    .evaluacionesCompletas(resumenCompletas)
                    .build());
        }
        return resultado;
    }

    /**
     * Pasos 5 y 6 de CU28: devuelve las evaluaciones registradas para un puesto, o lanza error MSG028_01
     * si el puesto no posee evaluaciones.
     */
    public List<EvaluacionDTO> seleccionarEvaluaciones(Integer codigoPuesto) {
        Puesto puesto = obtenerPuestoActivo(codigoPuesto);
        List<Evaluacion> evaluaciones = evaluacionDAO.buscarPorPuesto(puesto.getCodigo());
        if (evaluaciones.isEmpty()) {
            throw new ReglaNegocioException(MSG028_01);
        }

        List<EvaluacionDTO> dtos = new ArrayList<>();
        for (Evaluacion ev : evaluaciones) {
            List<Cuestionario> cuestionarios =
                    cuestionarioDAO.buscarPorEvaluacion(ev.getIdEvaluacion());
            int completos = (int) cuestionarios.stream()
                    .filter(c -> c.getEstado() == EstadoCuestionario.COMPLETO)
                    .count();

            dtos.add(EvaluacionDTO.builder()
                    .idEvaluacion(ev.getIdEvaluacion())
                    .nroEvaluacion(ev.getNroEvaluacion())
                    .nombrePuesto(puesto.getNombre())
                    .fechaCreacion(ev.getFechaCreacion())
                    .cantidadCuestionarios(cuestionarios.size())
                    .cantidadCompletos(completos)
                    .build());
        }
        return dtos;
    }

    /**
     * Paso 7 de CU28: genera el Orden de Mérito para las evaluaciones seleccionadas de un puesto
     * utilizando {@link OrdenDeMeritoBuilder}.
     */
    public OrdenDeMeritoDTO generarOrdenDeMerito(
            Integer codigoPuesto, List<Integer> idsEvaluaciones, Integer idUsuario) {
        Puesto puesto = obtenerPuestoActivo(codigoPuesto);
        List<Evaluacion> evaluacionesDelPuesto = evaluacionDAO.buscarPorPuesto(puesto.getCodigo());
        if (evaluacionesDelPuesto.isEmpty()) {
            throw new ReglaNegocioException(MSG028_01);
        }

        if (idsEvaluaciones == null || idsEvaluaciones.isEmpty()) {
            throw new ReglaNegocioException(MSG_SELECCIONAR_EVALUACION);
        }
        Set<Integer> seleccionadasSet = idsEvaluaciones.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (seleccionadasSet.isEmpty()) {
            throw new ReglaNegocioException(MSG_SELECCIONAR_EVALUACION);
        }

        List<Evaluacion> evaluacionesElegidas = evaluacionesDelPuesto.stream()
                .filter(ev -> seleccionadasSet.contains(ev.getIdEvaluacion()))
                .toList();
        if (evaluacionesElegidas.isEmpty()) {
            throw new ReglaNegocioException(
                    "Ninguna de las evaluaciones seleccionadas pertenece al puesto indicado");
        }

        String emisor = resolverNombreEmisor(idUsuario);

        OrdenDeMeritoBuilder builder = OrdenDeMeritoBuilder.nuevo()
                .paraPuesto(puesto.getCodigo(), puesto.getNombre(), puesto.getNombreEmpresa())
                .conFechaGeneracion(LocalDate.now())
                .emitidoPor(emisor);

        for (Evaluacion ev : evaluacionesElegidas) {
            List<Cuestionario> cuestionarios =
                    cuestionarioDAO.buscarPorEvaluacion(ev.getIdEvaluacion());
            builder.agregarEvaluacion("Evaluación #" + ev.getNroEvaluacion()
                    + " (" + ev.getFechaCreacion() + " — " + cuestionarios.size() + " cuestionarios)");

            for (Cuestionario cuestionario : cuestionarios) {
                if (cuestionario.getEstado() == EstadoCuestionario.COMPLETO) {
                    boolean[] cumpleTodas = {true};
                    double puntajeFinal = calcularPuntajeFinal(cuestionario, puesto, cumpleTodas);
                    LineaOrdenDeMeritoDTO linea = construirLineaBase(
                            cuestionario, ev.getNroEvaluacion(), puntajeFinal);
                    builder.agregarCandidatoCompleto(linea, cumpleTodas[0]);
                } else {
                    LineaOrdenDeMeritoDTO linea = construirLineaBase(
                            cuestionario, ev.getNroEvaluacion(), null);
                    linea.setEstadoFinal(cuestionario.getEstado().name());
                    builder.agregarCandidatoResto(linea);
                }
            }
        }

        return builder.build();
    }

    /**
     * Pasos 8 y 9 de CU28: emite el HTML imprimible del Orden de Mérito mediante {@link ReporteOrdenDeMerito}.
     */
    public String imprimirOrdenDeMerito(OrdenDeMeritoDTO orden) {
        if (orden == null) {
            throw new ReglaNegocioException("Los datos del orden de mérito son obligatorios para imprimir");
        }
        ReporteOrdenDeMerito reporte = new ReporteOrdenDeMerito(orden);
        return reporte.emitirReporte();
    }

    /**
     * Calcula el puntaje final en escala 0..100 y determina en {@code cumpleTodas[0]} si el candidato
     * alcanzó el {@code puntajeMinimo} en todas las competencias exigidas por el puesto (Decisión #5).
     */
    private double calcularPuntajeFinal(
            Cuestionario cuestionario, Puesto puesto, boolean[] cumpleTodas) {
        List<ResultadoCompetencia> resultados =
                resultadoCompetenciaDAO.buscarPorCuestionario(cuestionario.getIdCuestionario());
        Map<Integer, Double> puntajeObtenidoPorComp = new HashMap<>();
        for (ResultadoCompetencia rc : resultados) {
            if (rc.getCompetencia() != null && rc.getCompetencia().getIdCompetencia() != null) {
                puntajeObtenidoPorComp.put(
                        rc.getCompetencia().getIdCompetencia(), rc.getPuntajeObtenido());
            }
        }

        Map<Integer, Double> maximoPosiblePorComp =
                maximoPosiblePorCompetencia(cuestionario.getIdCuestionario());

        List<PuestoCompetencia> competenciasPuesto = puesto.getCompetencias() == null
                ? List.of()
                : puesto.getCompetencias();
        if (competenciasPuesto.isEmpty()) {
            cumpleTodas[0] = false;
            return 0.0;
        }

        boolean aproboTodas = true;
        List<Double> proporciones = new ArrayList<>();

        for (PuestoCompetencia pc : competenciasPuesto) {
            Competencia comp = pc.getCompetencia();
            if (comp == null || comp.getIdCompetencia() == null) {
                continue;
            }
            Double obtenido = puntajeObtenidoPorComp.get(comp.getIdCompetencia());
            double minimo = pc.getPuntajeMinimo() != null ? pc.getPuntajeMinimo() : 0.0;

            if (obtenido == null || obtenido + 1e-9 < minimo) {
                aproboTodas = false;
            }

            double obtenidoSeguro = obtenido != null ? obtenido : 0.0;
            double maximoComp = maximoPosiblePorComp.getOrDefault(comp.getIdCompetencia(), 10.0);
            double proporcion = maximoComp > 0.0
                    ? Math.min(obtenidoSeguro / maximoComp, 1.0)
                    : 0.0;
            proporciones.add(proporcion);
        }

        cumpleTodas[0] = aproboTodas;
        if (proporciones.isEmpty()) {
            return 0.0;
        }
        double promedio = proporciones.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0.0);

        return BigDecimal.valueOf(promedio * 100.0)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /**
     * Para cada competencia contestada en el cuestionario, calcula el puntaje máximo posible en la misma
     * escala que {@link ResultadoCompetencia} usando la mayor ponderación vigente de cada pregunta respondida.
     */
    private Map<Integer, Double> maximoPosiblePorCompetencia(Integer idCuestionario) {
        List<RespuestaCandidato> respuestas =
                respuestaCandidatoDAO.buscarPorCuestionario(idCuestionario);

        // Agrupar: idCompetencia -> (idFactor -> lista de máximos por pregunta respondida)
        Map<Integer, Map<Integer, List<Double>>> maximosPorCompYFactor = new HashMap<>();

        for (RespuestaCandidato rc : respuestas) {
            if (rc.getBloquePregunta() == null || rc.getBloquePregunta().getPregunta() == null) {
                continue;
            }
            Pregunta pregunta = rc.getBloquePregunta().getPregunta();
            Factor factor = pregunta.getFactor();
            Competencia comp = factor != null ? factor.getCompetencia() : null;
            if (factor == null || comp == null
                    || factor.getIdFactor() == null || comp.getIdCompetencia() == null) {
                continue;
            }

            double maxPregunta = maximaPonderacionVigente(pregunta, rc.getOpcion());
            maximosPorCompYFactor
                    .computeIfAbsent(comp.getIdCompetencia(), k -> new HashMap<>())
                    .computeIfAbsent(factor.getIdFactor(), k -> new ArrayList<>())
                    .add(maxPregunta);
        }

        Map<Integer, Double> resultado = new HashMap<>();
        for (var entryComp : maximosPorCompYFactor.entrySet()) {
            Integer idComp = entryComp.getKey();
            List<Double> maximosFactores = new ArrayList<>();
            for (List<Double> maxPreguntasFactor : entryComp.getValue().values()) {
                double sumaMaxFactor = maxPreguntasFactor.stream()
                        .mapToDouble(Double::doubleValue)
                        .sum();
                double divisor = maxPreguntasFactor.size() >= CuestionarioBuilder.PREGUNTAS_POR_FACTOR
                        ? CuestionarioBuilder.PREGUNTAS_POR_FACTOR
                        : Math.max(maxPreguntasFactor.size(), 1);
                maximosFactores.add(sumaMaxFactor / divisor);
            }
            double promedioMaxComp = maximosFactores.stream()
                    .mapToDouble(Double::doubleValue)
                    .average()
                    .orElse(10.0);
            resultado.put(idComp, promedioMaxComp);
        }
        return resultado;
    }

    private double maximaPonderacionVigente(Pregunta pregunta, Opcion opcionRespondida) {
        List<Opcion> vigentes = pregunta.obtenerOpcionesActivas();
        List<Opcion> fuente = !vigentes.isEmpty()
                ? vigentes
                : (pregunta.getOpciones() != null ? pregunta.getOpciones() : List.of());

        double max = fuente.stream()
                .map(Opcion::getPonderacion)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0.0);

        if (max <= 0.0 && opcionRespondida != null && opcionRespondida.getPonderacion() != null) {
            return Math.max(opcionRespondida.getPonderacion(), 10.0);
        }
        return max > 0.0 ? max : 10.0;
    }

    private LineaOrdenDeMeritoDTO construirLineaBase(
            Cuestionario c, Integer nroEvaluacion, Double puntajeFinal) {
        Candidato cand = c.getCandidato();
        Usuario u = cand != null ? cand.getUsuario() : null;

        LocalDateTime fechaFin = (c.getFechaFinalizacion() != null && c.getHoraFinalizacion() != null)
                ? LocalDateTime.of(c.getFechaFinalizacion(), c.getHoraFinalizacion())
                : c.getFechaHoraCambioEstado();

        return LineaOrdenDeMeritoDTO.builder()
                .nroEvaluacion(nroEvaluacion)
                .tipoDocumento(u != null ? u.getTipoDocumento() : null)
                .nroDocumento(u != null ? u.getNroDocumento() : null)
                .apellidoCandidato(u != null ? u.getApellido() : null)
                .nombreCandidato(u != null ? u.getNombre() : null)
                .puntajeFinal(puntajeFinal)
                .fechaInicio(c.getFechaHoraInicio())
                .fechaFin(fechaFin)
                .fechaUltimoIngreso(c.getFechaHoraUltimoIngreso())
                .accesos(c.getCantidadAccesos() != null ? c.getCantidadAccesos() : 0)
                .build();
    }

    private String etiquetaCandidato(Cuestionario c) {
        Candidato cand = c.getCandidato();
        Usuario u = cand != null ? cand.getUsuario() : null;
        if (u == null) {
            return "Candidato #" + (cand != null ? cand.getLegajoCandidato() : "?");
        }
        return u.getApellido() + ", " + u.getNombre();
    }

    private String resolverNombreEmisor(Integer idUsuario) {
        if (idUsuario == null) {
            return "CONSULTOR";
        }
        return usuarioDAO.buscarPorId(idUsuario)
                .map(u -> u.getApellido() + ", " + u.getNombre()
                        + " (" + u.getTipoDocumento() + " " + u.getNroDocumento() + ")")
                .orElse("CONSULTOR");
    }

    private Puesto obtenerPuestoActivo(Integer codigoPuesto) {
        if (codigoPuesto == null) {
            throw new ReglaNegocioException("El código del puesto es obligatorio");
        }
        Puesto puesto = puestoDAO.buscarPorCodigo(codigoPuesto)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un puesto con código " + codigoPuesto));
        if (!Boolean.TRUE.equals(puesto.getEstaActivo())) {
            throw new ReglaNegocioException(
                    "El puesto con código " + codigoPuesto + " no se encuentra activo");
        }
        return puesto;
    }
}
