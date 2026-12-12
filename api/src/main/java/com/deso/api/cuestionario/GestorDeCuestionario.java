package com.deso.api.cuestionario;

import com.deso.api.competencia.Competencia;
import com.deso.api.configuracion.ConfiguracionSistema;
import com.deso.api.configuracion.IConfiguracionDAO;
import com.deso.api.cuestionario.builder.CuestionarioBuilder;
import com.deso.api.cuestionario.dto.AccesoCandidatoCuestionarioRequestDTO;
import com.deso.api.cuestionario.dto.BloqueCuestionarioDTO;
import com.deso.api.cuestionario.dto.CuestionarioDTO;
import com.deso.api.cuestionario.dto.OpcionCuestionarioDTO;
import com.deso.api.cuestionario.dto.PreguntaCuestionarioDTO;
import com.deso.api.cuestionario.dto.RespuestaCandidatoDTO;
import com.deso.api.cuestionario.dto.ResultadoGuardadoBloqueDTO;
import com.deso.api.cuestionario.state.EstadoCuestionarioState;
import com.deso.api.cuestionario.state.EstadoCuestionarioStateFactory;
import com.deso.api.evaluacion.Evaluacion;
import com.deso.api.excepciones.AutenticacionFallidaException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.IFactorDAO;
import com.deso.api.pregunta.IPreguntaDAO;
import com.deso.api.pregunta.Opcion;
import com.deso.api.pregunta.Pregunta;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.ICandidatoDAO;
import com.deso.api.usuario.Usuario;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio del CU26 — Completar Cuestionario.
 * Aplica el Patrón State ({@link EstadoCuestionarioState}) para controlar el ciclo de vida del cuestionario
 * y el Patrón Builder ({@link CuestionarioBuilder}) para sortear preguntas por factor y construir los bloques.
 */
@Service
@Transactional
public class GestorDeCuestionario {

    public static final String MSG_AUTH_CANDIDATO_INVALIDA =
            "Los datos ingresados no son válidos o no existe un cuestionario para el Candidato";
    public static final String MSG26_01 =
            "Complete todas las preguntas antes de continuar con el cuestionario";
    public static final String MSG_FINALIZADO =
            "Cuestionario Finalizado ¡Gracias por su tiempo!";

    private static final DateTimeFormatter FORMATO_FECHA_MENSAJE =
            DateTimeFormatter.ofPattern("dd/MM HH:mm:ss");
    private static final String INSTRUCCIONES_DEFAULT =
            "BIENVENIDO AL SISTEMA DE EVALUACION DE PERFILES CAPIT@L HUMANO. "
                    + "LEA ATENTAMENTE CADA PREGUNTA Y SELECCIONE UNA UNICA OPCION DE RESPUESTA POR PREGUNTA. "
                    + "UNA VEZ AVANZADO UN BLOQUE NO PODRA RETROCEDER A MODIFICAR SUS RESPUESTAS ANTERIORES.";

    private final ICuestionarioDAO cuestionarioDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final IBloqueCuestionarioDAO bloqueCuestionarioDAO;
    private final IRespuestaCandidatoDAO respuestaCandidatoDAO;
    private final IResultadoFactorDAO resultadoFactorDAO;
    private final IResultadoCompetenciaDAO resultadoCompetenciaDAO;
    private final IFactorDAO factorDAO;
    private final IPreguntaDAO preguntaDAO;
    private final ICandidatoDAO candidatoDAO;
    private final EstadoCuestionarioStateFactory stateFactory;

    public GestorDeCuestionario(
            ICuestionarioDAO cuestionarioDAO,
            IConfiguracionDAO configuracionDAO,
            IBloqueCuestionarioDAO bloqueCuestionarioDAO,
            IRespuestaCandidatoDAO respuestaCandidatoDAO,
            IResultadoFactorDAO resultadoFactorDAO,
            IResultadoCompetenciaDAO resultadoCompetenciaDAO,
            IFactorDAO factorDAO,
            IPreguntaDAO preguntaDAO,
            ICandidatoDAO candidatoDAO,
            EstadoCuestionarioStateFactory stateFactory) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.configuracionDAO = configuracionDAO;
        this.bloqueCuestionarioDAO = bloqueCuestionarioDAO;
        this.respuestaCandidatoDAO = respuestaCandidatoDAO;
        this.resultadoFactorDAO = resultadoFactorDAO;
        this.resultadoCompetenciaDAO = resultadoCompetenciaDAO;
        this.factorDAO = factorDAO;
        this.preguntaDAO = preguntaDAO;
        this.candidatoDAO = candidatoDAO;
        this.stateFactory = stateFactory;
    }

    /**
     * Valida credenciales del candidato (documento + clave de 8 caracteres) y retorna el estado/instrucciones
     * de su cuestionario activo. Permite ejecutar CU26 de extremo a extremo e integrarse con CU01.
     */
    @Transactional(noRollbackFor = {AutenticacionFallidaException.class, ReglaNegocioException.class})
    public CuestionarioDTO accederConCredenciales(AccesoCandidatoCuestionarioRequestDTO request) {
        if (request == null
                || request.getTipoDocumento() == null || request.getTipoDocumento().isBlank()
                || request.getNroDocumento() == null || request.getNroDocumento().isBlank()
                || request.getClaveAcceso() == null || request.getClaveAcceso().isBlank()) {
            throw new AutenticacionFallidaException(MSG_AUTH_CANDIDATO_INVALIDA);
        }

        Candidato candidato = candidatoDAO.buscarActivoPorDocumento(
                        request.getTipoDocumento(), request.getNroDocumento())
                .orElseThrow(() -> new AutenticacionFallidaException(MSG_AUTH_CANDIDATO_INVALIDA));

        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(
                        candidato.getLegajoCandidato())
                .orElseThrow(() -> new AutenticacionFallidaException(MSG_AUTH_CANDIDATO_INVALIDA));

        if (!cuestionario.getClaveAcceso().equals(request.getClaveAcceso().trim())) {
            throw new AutenticacionFallidaException(MSG_AUTH_CANDIDATO_INVALIDA);
        }

        return obtenerCuestionarioActivo(candidato.getLegajoCandidato());
    }

    /**
     * Paso 1 de CU26: verifica límites de tiempo, accesos máximos y devuelve las instrucciones
     * del cuestionario activo/en proceso del candidato.
     */
    public CuestionarioDTO obtenerCuestionarioActivo(Integer legajo) {
        if (legajo == null) {
            throw new ReglaNegocioException("El número de legajo del candidato es obligatorio");
        }
        Cuestionario cuestionario = cuestionarioDAO.buscarActivoPorCandidato(legajo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "El candidato no posee ningún cuestionario activo o en proceso"));

        ConfiguracionSistema config = configuracionDAO.obtener().orElse(null);
        LocalDateTime ahora = LocalDateTime.now();

        // 1.A: EN_PROCESO y superó tiempo máximo en minutos
        if (cuestionario.getEstado() == EstadoCuestionario.EN_PROCESO
                && verificarLimiteTiempoExcedido(cuestionario, ahora)) {
            actualizarEstadoIncompleto(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
            String fechaRef = cuestionario.getFechaHoraInicio() != null
                    ? cuestionario.getFechaHoraInicio().format(FORMATO_FECHA_MENSAJE)
                    : ahora.format(FORMATO_FECHA_MENSAJE);
            String msg = "Se excedió el límite de tiempo de su último intento del cuestionario. "
                    + "Fecha de realización: " + fechaRef;
            return mapearCuestionarioADTO(cuestionario, config, ahora, msg);
        }

        // 1.B: ACTIVO y superó tiempo máximo activo en horas para empezarlo
        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO
                && verificarLimiteTiempoActivoExcedido(cuestionario, config, ahora)) {
            LocalDateTime fechaLimite = calcularFechaLimiteActivo(cuestionario, config);
            actualizarEstadoSinContestar(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
            String msg = "Ha excedido el límite de tiempo para empezar el cuestionario. "
                    + "Fecha límite: " + fechaLimite.format(FORMATO_FECHA_MENSAJE);
            return mapearCuestionarioADTO(cuestionario, config, ahora, msg);
        }

        // Control de accesos máximos permitidos (precondición CU26)
        int accesosActuales = cuestionario.getCantidadAccesos() != null
                ? cuestionario.getCantidadAccesos()
                : 0;
        int permitidos = cuestionario.getAccesosPermitidos() != null
                ? cuestionario.getAccesosPermitidos()
                : 3;
        if (accesosActuales >= permitidos) {
            actualizarEstadoIncompleto(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
            String msg = "Ha superado la cantidad máxima de accesos permitidos ("
                    + permitidos + "). El cuestionario quedó en estado INCOMPLETO.";
            return mapearCuestionarioADTO(cuestionario, config, ahora, msg);
        }

        // Cuestionario vigente: incrementa cantidadAccesos y registra fechaHoraUltimoIngreso vía State
        EstadoCuestionarioState state = stateFactory.obtenerState(cuestionario);
        state.registrarIngreso(cuestionario, ahora);
        cuestionarioDAO.modificar(cuestionario);

        return mapearCuestionarioADTO(cuestionario, config, ahora, null);
    }

    /**
     * Paso 3 de CU26: inicia el cuestionario (armando bloques con {@link CuestionarioBuilder} si estaba ACTIVO,
     * o recuperando el progreso si estaba EN_PROCESO) y devuelve el primer bloque pendiente.
     */
    public BloqueCuestionarioDTO iniciarCuestionario(Integer idCuestionario) {
        Cuestionario cuestionario = buscarCuestionarioExistente(idCuestionario);
        ConfiguracionSistema config = configuracionDAO.obtener().orElse(null);
        LocalDateTime ahora = LocalDateTime.now();

        if (cuestionario.getEstado() == EstadoCuestionario.ACTIVO) {
            if (verificarLimiteTiempoActivoExcedido(cuestionario, config, ahora)) {
                actualizarEstadoSinContestar(cuestionario, ahora);
                cuestionarioDAO.modificar(cuestionario);
                throw new ReglaNegocioException(
                        "Ha excedido el límite de tiempo para empezar el cuestionario.");
            }
            armarBloquesConBuilder(cuestionario, config);
            stateFactory.obtenerState(cuestionario).iniciar(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
        } else if (cuestionario.getEstado() == EstadoCuestionario.EN_PROCESO) {
            if (verificarLimiteTiempoExcedido(cuestionario, ahora)) {
                actualizarEstadoIncompleto(cuestionario, ahora);
                cuestionarioDAO.modificar(cuestionario);
                throw new ReglaNegocioException(
                        "Se excedió el límite de tiempo de su último intento del cuestionario.");
            }
            stateFactory.obtenerState(cuestionario).iniciar(cuestionario, ahora);
        } else {
            throw new ReglaNegocioException(
                    "El cuestionario no puede iniciarse porque se encuentra en estado "
                            + cuestionario.getEstado());
        }

        List<BloqueCuestionario> bloques = bloqueCuestionarioDAO.buscarPorCuestionario(idCuestionario);
        BloqueCuestionario pendiente = obtenerPrimerBloquePendiente(bloques)
                .orElseThrow(() -> new ReglaNegocioException(
                        "El cuestionario no posee bloques pendientes de responder"));

        long segundosRestantes = calcularSegundosRestantes(cuestionario, ahora);
        return mapearBloqueADTO(cuestionario, pendiente, bloques.size(), segundosRestantes);
    }

    /**
     * Pasos 5 a 7 de CU26: valida y persiste las respuestas de un bloque sin permitir retroceder
     * a bloques anteriores. Si era el último bloque, calcula los puntajes y finaliza el cuestionario.
     */
    public ResultadoGuardadoBloqueDTO guardarRespuestasBloque(
            Integer idCuestionario,
            Integer nroBloque,
            List<RespuestaCandidatoDTO> respuestasRequest) {
        if (nroBloque == null) {
            throw new ReglaNegocioException("Debe indicar el número de bloque a guardar");
        }

        Cuestionario cuestionario = buscarCuestionarioExistente(idCuestionario);
        if (cuestionario.getEstado() != EstadoCuestionario.EN_PROCESO) {
            throw new ReglaNegocioException(
                    "Solo se pueden guardar respuestas en un cuestionario EN_PROCESO (estado actual: "
                            + cuestionario.getEstado() + ")");
        }

        LocalDateTime ahora = LocalDateTime.now();
        if (verificarLimiteTiempoExcedido(cuestionario, ahora)) {
            actualizarEstadoIncompleto(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
            return ResultadoGuardadoBloqueDTO.builder()
                    .tiempoExpirado(true)
                    .cuestionarioFinalizado(true)
                    .estadoFinal(EstadoCuestionario.INCOMPLETO)
                    .mensaje("Se agotó el tiempo máximo del cuestionario. El cuestionario quedó INCOMPLETO.")
                    .build();
        }

        List<BloqueCuestionario> bloques = bloqueCuestionarioDAO.buscarPorCuestionario(idCuestionario);
        BloqueCuestionario primerPendiente = obtenerPrimerBloquePendiente(bloques)
                .orElseThrow(() -> new ReglaNegocioException(
                        "Todos los bloques del cuestionario ya fueron respondidos"));

        if (!Objects.equals(primerPendiente.getNumeroBloque(), nroBloque)) {
            throw new ReglaNegocioException(
                    "No se permite retroceder a bloques completados ni saltear bloques. "
                            + "El bloque actual a responder es el #" + primerPendiente.getNumeroBloque());
        }

        Map<Integer, Integer> opcionElegidaPorBloquePregunta = new HashMap<>();
        if (respuestasRequest != null) {
            for (RespuestaCandidatoDTO dto : respuestasRequest) {
                if (dto != null && dto.getIdBloquePregunta() != null && dto.getIdOpcion() != null) {
                    opcionElegidaPorBloquePregunta.put(dto.getIdBloquePregunta(), dto.getIdOpcion());
                }
            }
        }

        List<BloquePregunta> preguntasDelBloque = primerPendiente.getPreguntas();
        if (opcionElegidaPorBloquePregunta.size() < preguntasDelBloque.size()
                || preguntasDelBloque.stream()
                        .anyMatch(bp -> !opcionElegidaPorBloquePregunta.containsKey(bp.getIdBloquePregunta()))) {
            return ResultadoGuardadoBloqueDTO.builder()
                    .preguntasSinResponder(true)
                    .cuestionarioFinalizado(false)
                    .estadoFinal(EstadoCuestionario.EN_PROCESO)
                    .mensaje(MSG26_01)
                    .build();
        }

        List<RespuestaCandidato> respuestasAGuardar = new ArrayList<>();
        for (BloquePregunta bp : preguntasDelBloque) {
            Integer idOpcion = opcionElegidaPorBloquePregunta.get(bp.getIdBloquePregunta());
            Opcion opcionValida = buscarOpcionValidaDePregunta(bp.getPregunta(), idOpcion);
            RespuestaCandidato rc = new RespuestaCandidato();
            rc.setBloquePregunta(bp);
            rc.setOpcion(opcionValida);
            rc.setFechaHoraRespuesta(ahora);
            bp.setRespuesta(rc);
            respuestasAGuardar.add(rc);
        }

        if (!primerPendiente.validarBloqueRespondido()) {
            return ResultadoGuardadoBloqueDTO.builder()
                    .preguntasSinResponder(true)
                    .cuestionarioFinalizado(false)
                    .estadoFinal(EstadoCuestionario.EN_PROCESO)
                    .mensaje(MSG26_01)
                    .build();
        }

        for (RespuestaCandidato rc : respuestasAGuardar) {
            respuestaCandidatoDAO.guardar(rc);
        }
        primerPendiente.setEstaCompleto(true);
        bloqueCuestionarioDAO.modificar(primerPendiente);

        var siguienteOpt = obtenerPrimerBloquePendiente(bloques);
        int totalBloques = bloques.size();

        if (siguienteOpt.isPresent()) {
            String msgAvance = "Ha respondido todas las preguntas del bloque "
                    + nroBloque + " de " + totalBloques;
            long segundosRestantes = calcularSegundosRestantes(cuestionario, ahora);
            BloqueCuestionarioDTO siguienteDTO = mapearBloqueADTO(
                    cuestionario, siguienteOpt.get(), totalBloques, segundosRestantes);

            return ResultadoGuardadoBloqueDTO.builder()
                    .preguntasSinResponder(false)
                    .cuestionarioFinalizado(false)
                    .estadoFinal(EstadoCuestionario.EN_PROCESO)
                    .mensaje(msgAvance)
                    .siguienteBloque(siguienteDTO)
                    .build();
        }

        // Era el último bloque -> Paso 8: calcular puntajes y marcar COMPLETO
        finalizarCuestionario(idCuestionario);
        return ResultadoGuardadoBloqueDTO.builder()
                .preguntasSinResponder(false)
                .cuestionarioFinalizado(true)
                .estadoFinal(EstadoCuestionario.COMPLETO)
                .mensaje(MSG_FINALIZADO)
                .siguienteBloque(null)
                .build();
    }

    /**
     * Paso 8 / Flujo 5.A de CU26: finaliza el cuestionario.
     * Si todos los bloques están respondidos, calcula {@link ResultadoFactor} y {@link ResultadoCompetencia}
     * y transiciona a COMPLETO; si faltan bloques por responder (ej. por expiración del reloj),
     * transiciona a INCOMPLETO.
     */
    public CuestionarioDTO finalizarCuestionario(Integer idCuestionario) {
        Cuestionario cuestionario = buscarCuestionarioExistente(idCuestionario);
        ConfiguracionSistema config = configuracionDAO.obtener().orElse(null);
        LocalDateTime ahora = LocalDateTime.now();

        if (cuestionario.getEstado() == EstadoCuestionario.COMPLETO
                || cuestionario.getEstado() == EstadoCuestionario.INCOMPLETO
                || cuestionario.getEstado() == EstadoCuestionario.SIN_CONTESTAR) {
            return mapearCuestionarioADTO(cuestionario, config, ahora, MSG_FINALIZADO);
        }

        List<BloqueCuestionario> bloques = bloqueCuestionarioDAO.buscarPorCuestionario(idCuestionario);
        boolean todosCompletos = !bloques.isEmpty()
                && bloques.stream().allMatch(b -> Boolean.TRUE.equals(b.getEstaCompleto()));

        if (todosCompletos) {
            calcularPuntajes(cuestionario);
            stateFactory.obtenerState(cuestionario).completar(cuestionario, ahora);
            cuestionarioDAO.modificar(cuestionario);
            return mapearCuestionarioADTO(cuestionario, config, ahora, MSG_FINALIZADO);
        }

        actualizarEstadoIncompleto(cuestionario, ahora);
        cuestionarioDAO.modificar(cuestionario);
        return mapearCuestionarioADTO(
                cuestionario,
                config,
                ahora,
                "El cuestionario finalizó en estado INCOMPLETO por quedar bloques sin responder.");
    }

    private void armarBloquesConBuilder(Cuestionario cuestionario, ConfiguracionSistema config) {
        int preguntasPorBloque = config != null && config.getPreguntasPorBloque() != null
                ? config.getPreguntasPorBloque()
                : 4;

        Puesto puesto = cuestionario.getEvaluacion().getPuesto();
        CuestionarioBuilder builder = CuestionarioBuilder.paraCuestionario(cuestionario)
                .conPreguntasPorBloque(preguntasPorBloque);

        List<PuestoCompetencia> competenciasPuesto = puesto.getCompetencias() == null
                ? List.of()
                : puesto.getCompetencias();

        for (PuestoCompetencia pc : competenciasPuesto) {
            Competencia comp = pc.getCompetencia();
            if (comp == null || !Boolean.TRUE.equals(comp.getEstaActivo())) {
                continue;
            }
            List<Factor> factores = factorDAO.buscarPorCompetencia(comp.getCodigo());
            for (Factor factor : factores) {
                List<Pregunta> preguntasFactor = preguntaDAO.buscarPorFactor(factor.getCodigo());
                builder.agregarFactorConPreguntas(preguntasFactor);
            }
        }

        List<BloqueCuestionario> bloques = builder.buildBloques();
        for (BloqueCuestionario bloque : bloques) {
            cuestionario.agregarBloque(bloque);
            bloqueCuestionarioDAO.guardar(bloque);
        }
    }

    private void calcularPuntajes(Cuestionario cuestionario) {
        Integer idCuestionario = cuestionario.getIdCuestionario();
        if (!resultadoCompetenciaDAO.buscarPorCuestionario(idCuestionario).isEmpty()) {
            return;
        }

        List<RespuestaCandidato> respuestas = respuestaCandidatoDAO.buscarPorCuestionario(idCuestionario);
        Map<Integer, List<RespuestaCandidato>> respuestasPorFactor = new HashMap<>();

        for (RespuestaCandidato rc : respuestas) {
            Factor factor = rc.getBloquePregunta().getPregunta().getFactor();
            if (factor != null && factor.getIdFactor() != null) {
                respuestasPorFactor
                        .computeIfAbsent(factor.getIdFactor(), k -> new ArrayList<>())
                        .add(rc);
            }
        }

        Puesto puesto = cuestionario.getEvaluacion().getPuesto();
        for (PuestoCompetencia pc : puesto.getCompetencias()) {
            Competencia competencia = pc.getCompetencia();
            if (competencia == null) {
                continue;
            }

            List<Factor> factoresCompetencia = factorDAO.buscarPorCompetencia(competencia.getCodigo());
            List<Double> puntajesFactoresEvaluados = new ArrayList<>();

            for (Factor factor : factoresCompetencia) {
                List<RespuestaCandidato> respFactor = respuestasPorFactor.get(factor.getIdFactor());
                if (respFactor == null || respFactor.isEmpty()) {
                    continue;
                }
                double sumaPonderaciones = respFactor.stream()
                        .map(RespuestaCandidato::getOpcion)
                        .filter(Objects::nonNull)
                        .mapToDouble(op -> op.getPonderacion() != null ? op.getPonderacion() : 0.0)
                        .sum();

                // Puntaje del factor = suma de ponderaciones de sus 2 preguntas / 2
                double puntajeFactor = sumaPonderaciones / CuestionarioBuilder.PREGUNTAS_POR_FACTOR;

                ResultadoFactor rf = new ResultadoFactor();
                rf.setCuestionario(cuestionario);
                rf.setFactor(factor);
                rf.setPuntajeObtenido(puntajeFactor);
                resultadoFactorDAO.guardar(rf);

                puntajesFactoresEvaluados.add(puntajeFactor);
            }

            if (!puntajesFactoresEvaluados.isEmpty()) {
                double promedioCompetencia = puntajesFactoresEvaluados.stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElse(0.0);

                ResultadoCompetencia rc = new ResultadoCompetencia();
                rc.setCuestionario(cuestionario);
                rc.setCompetencia(competencia);
                rc.setPuntajeObtenido(promedioCompetencia);
                resultadoCompetenciaDAO.guardar(rc);
            }
        }
    }

    private Opcion buscarOpcionValidaDePregunta(Pregunta pregunta, Integer idOpcion) {
        if (pregunta == null || pregunta.getOpciones() == null || idOpcion == null) {
            throw new ReglaNegocioException("Opción de respuesta inválida");
        }
        return pregunta.getOpciones().stream()
                .filter(op -> Objects.equals(op.getIdOpcion(), idOpcion))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioException(
                        "La opción seleccionada (" + idOpcion
                                + ") no pertenece a la pregunta #" + pregunta.getIdPregunta()));
    }

    private java.util.Optional<BloqueCuestionario> obtenerPrimerBloquePendiente(
            List<BloqueCuestionario> bloques) {
        return bloques.stream()
                .sorted(Comparator.comparing(BloqueCuestionario::getNumeroBloque))
                .filter(b -> !Boolean.TRUE.equals(b.getEstaCompleto()))
                .findFirst();
    }

    private boolean verificarLimiteTiempoExcedido(Cuestionario cuestionario, LocalDateTime ahora) {
        if (cuestionario.getFechaHoraInicio() == null || cuestionario.getTiempoMaximoMinutos() == null) {
            return false;
        }
        LocalDateTime vencimiento = cuestionario.getFechaHoraInicio()
                .plusMinutes(cuestionario.getTiempoMaximoMinutos());
        return ahora.isAfter(vencimiento);
    }

    private boolean verificarLimiteTiempoActivoExcedido(
            Cuestionario cuestionario, ConfiguracionSistema config, LocalDateTime ahora) {
        if (cuestionario.getFechaCreacion() == null || cuestionario.getHoraCreacion() == null) {
            return false;
        }
        LocalDateTime limite = calcularFechaLimiteActivo(cuestionario, config);
        return ahora.isAfter(limite);
    }

    private LocalDateTime calcularFechaLimiteActivo(
            Cuestionario cuestionario, ConfiguracionSistema config) {
        int maxHoras = config != null && config.getTiempoMaximoActivoHoras() != null
                ? config.getTiempoMaximoActivoHoras()
                : 72;
        return LocalDateTime.of(cuestionario.getFechaCreacion(), cuestionario.getHoraCreacion())
                .plusHours(maxHoras);
    }

    private long calcularSegundosRestantes(Cuestionario cuestionario, LocalDateTime ahora) {
        int minutosMax = cuestionario.getTiempoMaximoMinutos() != null
                ? cuestionario.getTiempoMaximoMinutos()
                : 30;
        if (cuestionario.getFechaHoraInicio() == null) {
            return minutosMax * 60L;
        }
        LocalDateTime fin = cuestionario.getFechaHoraInicio().plusMinutes(minutosMax);
        long segundos = Duration.between(ahora, fin).getSeconds();
        return Math.max(segundos, 0L);
    }

    private void actualizarEstadoIncompleto(Cuestionario cuestionario, LocalDateTime ahora) {
        stateFactory.obtenerState(cuestionario).marcarIncompleto(cuestionario, ahora);
    }

    private void actualizarEstadoSinContestar(Cuestionario cuestionario, LocalDateTime ahora) {
        stateFactory.obtenerState(cuestionario).marcarSinContestar(cuestionario, ahora);
    }

    private Cuestionario buscarCuestionarioExistente(Integer idCuestionario) {
        if (idCuestionario == null) {
            throw new ReglaNegocioException("El identificador del cuestionario es obligatorio");
        }
        return cuestionarioDAO.buscarPorId(idCuestionario)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un cuestionario con ID " + idCuestionario));
    }

    private CuestionarioDTO mapearCuestionarioADTO(
            Cuestionario c,
            ConfiguracionSistema config,
            LocalDateTime ahora,
            String mensajeEstado) {
        Candidato cand = c.getCandidato();
        Usuario u = cand != null ? cand.getUsuario() : null;
        Evaluacion ev = c.getEvaluacion();
        Puesto puesto = ev != null ? ev.getPuesto() : null;

        LocalDateTime fechaReferencia = c.getFechaHoraInicio() != null
                ? c.getFechaHoraInicio()
                : (c.getFechaCreacion() != null && c.getHoraCreacion() != null
                        ? LocalDateTime.of(c.getFechaCreacion(), c.getHoraCreacion())
                        : ahora);

        String instrucciones = config != null && config.getTextoInstrucciones() != null
                ? config.getTextoInstrucciones()
                : INSTRUCCIONES_DEFAULT;

        return CuestionarioDTO.builder()
                .idCuestionario(c.getIdCuestionario())
                .legajoCandidato(cand != null ? cand.getLegajoCandidato() : null)
                .nombreCandidato(u != null ? u.getNombre() : null)
                .apellidoCandidato(u != null ? u.getApellido() : null)
                .nombrePuesto(puesto != null ? puesto.getNombre() : null)
                .nombreEmpresa(puesto != null ? puesto.getNombreEmpresa() : null)
                .estado(c.getEstado())
                .tiempoMaximoMinutos(c.getTiempoMaximoMinutos())
                .fechaReferencia(fechaReferencia)
                .segundosRestantes(calcularSegundosRestantes(c, ahora))
                .cantidadAccesos(c.getCantidadAccesos())
                .accesosPermitidos(c.getAccesosPermitidos())
                .textoInstrucciones(instrucciones)
                .mensajeEstado(mensajeEstado)
                .build();
    }

    private BloqueCuestionarioDTO mapearBloqueADTO(
            Cuestionario cuestionario,
            BloqueCuestionario bloque,
            int totalBloques,
            long segundosRestantes) {
        List<PreguntaCuestionarioDTO> preguntasDTO = bloque.getPreguntas().stream()
                .sorted(Comparator.comparing(BloquePregunta::getOrden))
                .map(bp -> {
                    Pregunta p = bp.getPregunta();
                    List<OpcionCuestionarioDTO> opcionesDTO = p.obtenerOpcionesActivas().stream()
                            .map(op -> OpcionCuestionarioDTO.builder()
                                    .idOpcion(op.getIdOpcion())
                                    .ordenVisualizacion(
                                            op.getItemOpcion() != null
                                                    ? op.getItemOpcion().getOrdenVisualizacion()
                                                    : null)
                                    .descripcion(
                                            op.getItemOpcion() != null
                                                    ? op.getItemOpcion().getDescripcion()
                                                    : "")
                                    .build())
                            .toList();

                    return PreguntaCuestionarioDTO.builder()
                            .idBloquePregunta(bp.getIdBloquePregunta())
                            .orden(bp.getOrden())
                            .texto(p.getPregunta())
                            .descripcion(p.getDescripcion())
                            .opciones(opcionesDTO)
                            .build();
                })
                .toList();

        int nro = bloque.getNumeroBloque() != null ? bloque.getNumeroBloque() : 1;
        return BloqueCuestionarioDTO.builder()
                .idCuestionario(cuestionario.getIdCuestionario())
                .numeroBloque(nro)
                .totalBloques(totalBloques)
                .esUltimoBloque(nro == totalBloques)
                .segundosRestantes(segundosRestantes)
                .preguntas(preguntasDTO)
                .build();
    }
}
