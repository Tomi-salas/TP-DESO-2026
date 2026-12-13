package com.deso.api.evaluacion;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.configuracion.ConfiguracionSistema;
import com.deso.api.configuracion.IConfiguracionDAO;
import com.deso.api.cuestionario.Cuestionario;
import com.deso.api.cuestionario.EstadoCuestionario;
import com.deso.api.cuestionario.ICuestionarioDAO;
import com.deso.api.evaluacion.dto.CandidatoParaEvaluarDTO;
import com.deso.api.evaluacion.dto.ClavesCandidatoDTO;
import com.deso.api.evaluacion.dto.EvaluacionCreadaDTO;
import com.deso.api.evaluacion.dto.GenerarEvaluacionRequestDTO;
import com.deso.api.evaluacion.dto.PuestoCompetenciaResumenDTO;
import com.deso.api.evaluacion.dto.PuestoEvaluacionDTO;
import com.deso.api.evaluacion.exportacion.Exportable;
import com.deso.api.excepciones.ConflictoNegocioException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.IFactorDAO;
import com.deso.api.pregunta.IPreguntaDAO;
import com.deso.api.puesto.IPuestoDAO;
import com.deso.api.puesto.Puesto;
import com.deso.api.puesto.PuestoCompetencia;
import com.deso.api.usuario.Candidato;
import com.deso.api.usuario.ICandidatoDAO;
import com.deso.api.usuario.Usuario;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio del CU25 — Evaluar Candidatos.
 * Coordina la búsqueda y validación de candidatos, verificación de competencias evaluables (Decisión #6),
 * generación de claves únicas de 8 caracteres, creación de evaluaciones/cuestionarios y exportación a Excel
 * mediante el Patrón Adapter ({@link Exportable}).
 */
@Service
@Transactional
public class GestorDeEvaluaciones {

    public static final String MSG025_01 =
            "No ha seleccionado ningún candidato. Para continuar, seleccione al menos uno.";
    public static final String MSG025_02 =
            "Existen uno o más candidatos que tienen un cuestionario activo o en proceso. "
                    + "Para continuar, quítelos de la grilla candidatos a evaluar.";
    public static final String MSG025_03_PREFIJO =
            "Las siguientes competencias no pueden ser evaluadas: ";
    public static final String MSG025_04 =
            "No ha seleccionado ninguna función para evaluar. Para continuar, seleccione una.";
    public static final String MSG025_05 =
            "Datos guardados correctamente. ¿Desea exportar la lista de candidatos con sus claves a un archivo Excel?";

    private static final String ALFABETO_CLAVES = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int LONGITUD_CLAVE = 8;
    private static final DateTimeFormatter FORMATO_ARCHIVO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

    private final ICandidatoDAO candidatoDAO;
    private final IPuestoDAO puestoDAO;
    private final IFactorDAO factorDAO;
    private final IPreguntaDAO preguntaDAO;
    private final IEvaluacionDAO evaluacionDAO;
    private final ICuestionarioDAO cuestionarioDAO;
    private final IConfiguracionDAO configuracionDAO;
    private final GestorDeAuditoria gestorDeAuditoria;
    private final Exportable exportadorExcel;
    private final SecureRandom secureRandom = new SecureRandom();

    public GestorDeEvaluaciones(
            ICandidatoDAO candidatoDAO,
            IPuestoDAO puestoDAO,
            IFactorDAO factorDAO,
            IPreguntaDAO preguntaDAO,
            IEvaluacionDAO evaluacionDAO,
            ICuestionarioDAO cuestionarioDAO,
            IConfiguracionDAO configuracionDAO,
            GestorDeAuditoria gestorDeAuditoria,
            Exportable exportadorExcel) {
        this.candidatoDAO = candidatoDAO;
        this.puestoDAO = puestoDAO;
        this.factorDAO = factorDAO;
        this.preguntaDAO = preguntaDAO;
        this.evaluacionDAO = evaluacionDAO;
        this.cuestionarioDAO = cuestionarioDAO;
        this.configuracionDAO = configuracionDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
        this.exportadorExcel = exportadorExcel;
    }

    /**
     * Busca candidatos activos aplicando criterio "contiene" sobre nombre, apellido y número de candidato.
     */
    @Transactional(readOnly = true)
    public List<CandidatoParaEvaluarDTO> buscarCandidatosParaEvaluar(
            String nombre, String apellido, String nroCandidato) {
        return candidatoDAO.buscarPorFiltros(nombre, apellido, nroCandidato).stream()
                .map(this::mapearCandidatoADTO)
                .toList();
    }

    /**
     * Verifica cuáles de los candidatos indicados poseen actualmente un cuestionario ACTIVO o EN_PROCESO.
     *
     * @param legajos lista de legajos seleccionados
     * @return candidatos que ya poseen un cuestionario activo o en proceso
     */
    @Transactional(readOnly = true)
    public List<CandidatoParaEvaluarDTO> verificarCuestionariosActivos(List<Integer> legajos) {
        if (legajos == null || legajos.isEmpty()) {
            throw new ReglaNegocioException(MSG025_01);
        }
        Set<Integer> legajosUnicos = new LinkedHashSet<>();
        for (Integer legajo : legajos) {
            if (legajo != null) {
                legajosUnicos.add(legajo);
            }
        }
        if (legajosUnicos.isEmpty()) {
            throw new ReglaNegocioException(MSG025_01);
        }

        List<CandidatoParaEvaluarDTO> conCuestionarioActivo = new ArrayList<>();
        for (Integer legajo : legajosUnicos) {
            Candidato candidato = obtenerCandidatoActivo(legajo);
            if (cuestionarioDAO.buscarActivoPorCandidato(legajo).isPresent()) {
                conCuestionarioActivo.add(mapearCandidatoADTO(candidato));
            }
        }
        return conCuestionarioActivo;
    }

    /**
     * Retorna todos los puestos activos disponibles para evaluar candidatos.
     */
    @Transactional(readOnly = true)
    public List<PuestoEvaluacionDTO> obtenerPuestos() {
        return puestoDAO.buscarPorFiltros("", "", "").stream()
                .map(this::mapearPuestoADTO)
                .toList();
    }

    /**
     * Obtiene el detalle de un puesto activo con sus competencias y puntajes mínimos.
     */
    @Transactional(readOnly = true)
    public PuestoEvaluacionDTO seleccionarPuesto(Integer codigoPuesto) {
        if (codigoPuesto == null) {
            throw new ReglaNegocioException(MSG025_04);
        }
        return mapearPuestoADTO(obtenerPuestoActivo(codigoPuesto));
    }

    /**
     * Verifica las competencias requeridas por un puesto según la Decisión de Diseño #6:
     * una competencia es evaluable si tiene al menos un factor activo con 2 o más preguntas activas.
     *
     * @param codigoPuesto código del puesto a evaluar
     * @return lista de competencias que NO pueden ser evaluadas (vacía si todas son evaluables)
     */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> verificarCompetenciasEvaluables(Integer codigoPuesto) {
        if (codigoPuesto == null) {
            throw new ReglaNegocioException(MSG025_04);
        }
        Puesto puesto = obtenerPuestoActivo(codigoPuesto);

        List<CompetenciaDTO> noEvaluables = new ArrayList<>();
        List<PuestoCompetencia> caracteristicas = puesto.getCompetencias() == null
                ? List.of()
                : puesto.getCompetencias();

        for (PuestoCompetencia pc : caracteristicas) {
            Competencia comp = pc.getCompetencia();
            if (comp == null) {
                continue;
            }
            if (!esCompetenciaEvaluable(comp)) {
                noEvaluables.add(CompetenciaDTO.builder()
                        .idCompetencia(comp.getIdCompetencia())
                        .codigo(comp.getCodigo())
                        .nombre(comp.getNombre())
                        .descripcion(comp.getDescripcion())
                        .tipo(comp.getTipo())
                        .estaActivo(comp.getEstaActivo())
                        .build());
            }
        }
        return noEvaluables;
    }

    /**
     * Genera claves de acceso únicas de 8 caracteres alfanuméricos para los candidatos seleccionados,
     * sin persistir todavía la evaluación (vista previa del Paso 3 de CU25).
     */
    @Transactional(readOnly = true)
    public List<ClavesCandidatoDTO> generarClaves(List<Integer> legajos) {
        List<CandidatoParaEvaluarDTO> bloqueados = verificarCuestionariosActivos(legajos);
        if (!bloqueados.isEmpty()) {
            throw new ConflictoNegocioException(construirMensajeCandidatosBloqueados(bloqueados));
        }

        Set<Integer> legajosUnicos = legajos.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Set<String> clavesEnLote = new HashSet<>();
        List<ClavesCandidatoDTO> resultado = new ArrayList<>();

        for (Integer legajo : legajosUnicos) {
            Candidato candidato = obtenerCandidatoActivo(legajo);
            Usuario usuario = candidato.getUsuario();
            String clave = generarClaveUnica(clavesEnLote);
            clavesEnLote.add(clave);

            resultado.add(ClavesCandidatoDTO.builder()
                    .apellido(usuario.getApellido())
                    .nombre(usuario.getNombre())
                    .tipoDocumento(usuario.getTipoDocumento())
                    .nroDocumento(usuario.getNroDocumento())
                    .nroCandidato(candidato.getLegajoCandidato())
                    .claveAcceso(clave)
                    .build());
        }
        return resultado;
    }

    /**
     * Persiste la nueva evaluación junto con un cuestionario en estado ACTIVO para cada candidato
     * y registra el alta en auditoría.
     */
    public EvaluacionCreadaDTO generarEvaluacion(GenerarEvaluacionRequestDTO request) {
        if (request == null || request.getCodigoPuesto() == null) {
            throw new ReglaNegocioException(MSG025_04);
        }
        if (request.getClaves() == null || request.getClaves().isEmpty()) {
            throw new ReglaNegocioException(MSG025_01);
        }

        Puesto puesto = obtenerPuestoActivo(request.getCodigoPuesto());

        List<CompetenciaDTO> noEvaluables = verificarCompetenciasEvaluables(puesto.getCodigo());
        if (!noEvaluables.isEmpty()) {
            String nombres = noEvaluables.stream()
                    .map(CompetenciaDTO::getNombre)
                    .collect(Collectors.joining(", "));
            throw new ReglaNegocioException(MSG025_03_PREFIJO + nombres);
        }

        List<Integer> legajos = request.getClaves().stream()
                .map(ClavesCandidatoDTO::getNroCandidato)
                .toList();
        List<CandidatoParaEvaluarDTO> bloqueados = verificarCuestionariosActivos(legajos);
        if (!bloqueados.isEmpty()) {
            throw new ConflictoNegocioException(construirMensajeCandidatosBloqueados(bloqueados));
        }

        ConfiguracionSistema config = configuracionDAO.obtener().orElse(null);
        int accesosPermitidos = config != null && config.getAccesosPermitidos() != null
                ? config.getAccesosPermitidos()
                : 3;
        int tiempoMaximoMinutos = config != null && config.getTiempoMaximoCuestionarioMinutos() != null
                ? config.getTiempoMaximoCuestionarioMinutos()
                : 30;

        int siguienteNroEvaluacion = evaluacionDAO.buscarPorPuesto(puesto.getCodigo()).stream()
                .map(Evaluacion::getNroEvaluacion)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 1;

        LocalDate hoy = LocalDate.now();
        LocalTime ahora = LocalTime.now();

        Evaluacion evaluacion = new Evaluacion();
        evaluacion.setPuesto(puesto);
        evaluacion.setNroEvaluacion(siguienteNroEvaluacion);
        evaluacion.setFechaCreacion(hoy);
        evaluacion.setHoraCreacion(ahora);

        Set<String> clavesEnLote = new HashSet<>();
        Set<Integer> legajosProcesados = new HashSet<>();
        List<ClavesCandidatoDTO> clavesPersistidas = new ArrayList<>();

        for (ClavesCandidatoDTO item : request.getClaves()) {
            if (item.getNroCandidato() == null || !legajosProcesados.add(item.getNroCandidato())) {
                throw new ReglaNegocioException(
                        "La lista de candidatos contiene legajos nulos o duplicados");
            }
            Candidato candidato = obtenerCandidatoActivo(item.getNroCandidato());
            String claveFinal = asegurarClaveValidaYUnica(item.getClaveAcceso(), clavesEnLote);
            clavesEnLote.add(claveFinal);

            Cuestionario cuestionario = new Cuestionario();
            cuestionario.setCandidato(candidato);
            cuestionario.setClaveAcceso(claveFinal);
            cuestionario.setEstado(EstadoCuestionario.ACTIVO);
            cuestionario.setFechaCreacion(hoy);
            cuestionario.setHoraCreacion(ahora);
            cuestionario.setCantidadAccesos(0);
            cuestionario.setAccesosPermitidos(accesosPermitidos);
            cuestionario.setTiempoMaximoMinutos(tiempoMaximoMinutos);

            evaluacion.agregarCuestionario(cuestionario);

            Usuario u = candidato.getUsuario();
            clavesPersistidas.add(ClavesCandidatoDTO.builder()
                    .apellido(u.getApellido())
                    .nombre(u.getNombre())
                    .tipoDocumento(u.getTipoDocumento())
                    .nroDocumento(u.getNroDocumento())
                    .nroCandidato(candidato.getLegajoCandidato())
                    .claveAcceso(claveFinal)
                    .build());
        }

        Evaluacion guardada = evaluacionDAO.guardar(evaluacion);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(), "ALTA", "Evaluacion", guardada.getIdEvaluacion());

        String nombreArchivo = construirNombreArchivoExcel(puesto.getNombre());

        return EvaluacionCreadaDTO.builder()
                .idEvaluacion(guardada.getIdEvaluacion())
                .nroEvaluacion(guardada.getNroEvaluacion())
                .codigoPuesto(puesto.getCodigo())
                .nombrePuesto(puesto.getNombre())
                .nombreEmpresa(puesto.getNombreEmpresa())
                .cantidadCuestionarios(clavesPersistidas.size())
                .mensaje(MSG025_05)
                .nombreArchivoSugerido(nombreArchivo)
                .claves(clavesPersistidas)
                .build();
    }

    /**
     * Genera los bytes del archivo Excel (.xls) delegando en el adaptador {@link Exportable}.
     */
    @Transactional(readOnly = true)
    public byte[] exportarListaCandidatosConClaves(List<ClavesCandidatoDTO> datos) {
        return exportadorExcel.exportarListaCandidatos(datos);
    }

    /**
     * Exporta el archivo Excel (.xls) a una ruta local delegando en el adaptador {@link Exportable}.
     */
    @Transactional(readOnly = true)
    public void exportarListaCandidatosConClaves(List<ClavesCandidatoDTO> datos, String ruta) {
        exportadorExcel.exportarListaCandidatos(datos, ruta);
    }

    /**
     * Construye el nombre sugerido del archivo Excel según formato {@code aaaa-mm-dd-hh-mm-NombreFuncion.xls}.
     */
    public String construirNombreArchivoExcel(String nombreFuncion) {
        String limpio = (nombreFuncion == null || nombreFuncion.isBlank())
                ? "Evaluacion"
                : nombreFuncion.trim().replaceAll("[^A-Za-z0-9_-]+", "_");
        return LocalDateTime.now().format(FORMATO_ARCHIVO) + "-" + limpio + ".xls";
    }

    private boolean esCompetenciaEvaluable(Competencia competencia) {
        if (!Boolean.TRUE.equals(competencia.getEstaActivo())) {
            return false;
        }
        List<Factor> factoresActivos = factorDAO.buscarPorCompetencia(competencia.getCodigo());
        for (Factor factor : factoresActivos) {
            if (preguntaDAO.buscarPorFactor(factor.getCodigo()).size() >= 2) {
                return true;
            }
        }
        return false;
    }

    private String generarClaveUnica(Set<String> clavesEnLote) {
        String clave;
        do {
            StringBuilder sb = new StringBuilder(LONGITUD_CLAVE);
            for (int i = 0; i < LONGITUD_CLAVE; i++) {
                sb.append(ALFABETO_CLAVES.charAt(secureRandom.nextInt(ALFABETO_CLAVES.length())));
            }
            clave = sb.toString();
        } while (clavesEnLote.contains(clave) || cuestionarioDAO.existsByClaveAcceso(clave));
        return clave;
    }

    private String asegurarClaveValidaYUnica(String claveSolicitada, Set<String> clavesEnLote) {
        if (claveSolicitada != null) {
            String normalizada = claveSolicitada.trim().toUpperCase();
            if (normalizada.matches("^[A-Z0-9]{8}$")
                    && !clavesEnLote.contains(normalizada)
                    && !cuestionarioDAO.existsByClaveAcceso(normalizada)) {
                return normalizada;
            }
        }
        return generarClaveUnica(clavesEnLote);
    }

    private Candidato obtenerCandidatoActivo(Integer legajo) {
        Candidato candidato = candidatoDAO.buscarPorLegajo(legajo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un candidato con número de legajo " + legajo));
        if (!Boolean.TRUE.equals(candidato.getEstaActivo())) {
            throw new ReglaNegocioException(
                    "El candidato con legajo " + legajo + " no se encuentra activo");
        }
        return candidato;
    }

    private Puesto obtenerPuestoActivo(Integer codigoPuesto) {
        Puesto puesto = puestoDAO.buscarPorCodigo(codigoPuesto)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un puesto con código " + codigoPuesto));
        if (!Boolean.TRUE.equals(puesto.getEstaActivo())) {
            throw new ReglaNegocioException(
                    "El puesto con código " + codigoPuesto + " no se encuentra activo");
        }
        return puesto;
    }

    private String construirMensajeCandidatosBloqueados(List<CandidatoParaEvaluarDTO> bloqueados) {
        String detalle = bloqueados.stream()
                .map(c -> c.getApellido() + ", " + c.getNombre() + " (#" + c.getLegajo() + ")")
                .collect(Collectors.joining("; "));
        return MSG025_02 + " Candidatos afectados: " + detalle;
    }

    private CandidatoParaEvaluarDTO mapearCandidatoADTO(Candidato c) {
        Usuario u = c.getUsuario();
        return CandidatoParaEvaluarDTO.builder()
                .legajo(c.getLegajoCandidato())
                .nombre(u != null ? u.getNombre() : null)
                .apellido(u != null ? u.getApellido() : null)
                .tipoDocumento(u != null ? u.getTipoDocumento() : null)
                .nroDocumento(u != null ? u.getNroDocumento() : null)
                .email(u != null ? u.getEmail() : null)
                .build();
    }

    private PuestoEvaluacionDTO mapearPuestoADTO(Puesto p) {
        List<PuestoCompetenciaResumenDTO> comps = p.getCompetencias() == null
                ? List.of()
                : p.getCompetencias().stream()
                .filter(pc -> pc.getCompetencia() != null)
                .sorted(Comparator.comparing(pc -> pc.getCompetencia().getNombre()))
                .map(pc -> PuestoCompetenciaResumenDTO.builder()
                        .codigoCompetencia(pc.getCompetencia().getCodigo())
                        .nombreCompetencia(pc.getCompetencia().getNombre())
                        .puntajeMinimo(pc.getPuntajeMinimo())
                        .build())
                .toList();

        return PuestoEvaluacionDTO.builder()
                .codigo(p.getCodigo())
                .nombre(p.getNombre())
                .nombreEmpresa(p.getNombreEmpresa())
                .descripcion(p.getDescripcion())
                .competencias(comps)
                .build();
    }
}
