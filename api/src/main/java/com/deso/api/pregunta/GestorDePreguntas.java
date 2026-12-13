package com.deso.api.pregunta;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.GestorDeCompetencias;
import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.Factor;
import com.deso.api.factor.GestorDeFactores;
import com.deso.api.factor.dto.FactorDTO;
import com.deso.api.opcionrespuesta.GestorOpcionesDeRespuestas;
import com.deso.api.opcionrespuesta.ItemOpcion;
import com.deso.api.opcionrespuesta.OpcionRespuesta;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaDTO;
import com.deso.api.pregunta.dto.OpcionDTO;
import com.deso.api.pregunta.dto.OperacionPreguntaResponseDTO;
import com.deso.api.pregunta.dto.PreguntaDTO;
import com.deso.api.pregunta.dto.PreguntaRequestDTO;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio de CU20 (Gestionar), CU21 (Alta), CU22 (Modificación) y CU23 (Baja) de Preguntas.
 */
@Service
@Transactional
public class GestorDePreguntas {

    public static final String MSG020_01 = "Este campo es obligatorio";
    public static final String MSG020_02 = "El campo excede su longitud máxima";
    public static final String MSG020_05 =
            "Las ponderaciones deben ser positivas o cero y su suma debe ser igual a 10";
    public static final String MSG020_06 = "Debe ingresar al menos un criterio de búsqueda";
    public static final String MSG_MODIFICACION_OK = "La operación ha culminado con éxito";

    private static final double SUMA_PONDERACIONES_ESPERADA = 10.0;
    private static final double TOLERANCIA = 0.001;

    private final IPreguntaDAO preguntaDAO;
    private final GestorDeCompetencias gestorDeCompetencias;
    private final GestorDeFactores gestorDeFactores;
    private final GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;
    private final GestorDeAuditoria gestorDeAuditoria;

    public GestorDePreguntas(
            IPreguntaDAO preguntaDAO,
            GestorDeCompetencias gestorDeCompetencias,
            GestorDeFactores gestorDeFactores,
            GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas,
            GestorDeAuditoria gestorDeAuditoria) {
        this.preguntaDAO = preguntaDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
        this.gestorDeFactores = gestorDeFactores;
        this.gestorOpcionesDeRespuestas = gestorOpcionesDeRespuestas;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    /** CU20 / CU21: Catálogo de competencias activas para filtros y formulario. */
    @Transactional(readOnly = true)
    public List<CompetenciaDTO> obtenerCompetencias() {
        return gestorDeCompetencias.buscarCompetencias("");
    }

    /** CU20 / CU21: Factores activos de una competencia seleccionada. */
    @Transactional(readOnly = true)
    public List<FactorDTO> obtenerFactoresPorCompetencia(Integer codigoCompetencia) {
        return gestorDeFactores.buscarFactoresPorCompetencia(codigoCompetencia);
    }

    /** CU21 / CU22: Catálogo de opciones de respuesta activas con sus ítems. */
    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> obtenerOpcionesDeRespuesta() {
        return gestorOpcionesDeRespuestas.buscarOpciones("");
    }

    /** CU20: Busca preguntas activas exigiendo al menos un criterio de búsqueda (MSG020_06). */
    @Transactional(readOnly = true)
    public List<PreguntaDTO> buscarPreguntas(
            Integer codigoCompetencia, Integer codigoFactor, String nombre) {
        boolean sinNombre = (nombre == null || nombre.isBlank());
        if (codigoCompetencia == null && codigoFactor == null && sinNombre) {
            throw new ReglaNegocioException(MSG020_06);
        }
        return preguntaDAO.buscarPorFiltros(codigoCompetencia, codigoFactor, nombre).stream()
                .map(this::aDTO)
                .toList();
    }

    /** Obtiene el detalle de una pregunta activa por ID (útil para inicializar CU22). */
    @Transactional(readOnly = true)
    public PreguntaDTO obtenerPreguntaPorId(Integer idPregunta) {
        return aDTO(buscarPreguntaActiva(idPregunta));
    }

    /** CU21: Dar de alta una nueva pregunta con sus opciones ponderadas y auditoría. */
    public OperacionPreguntaResponseDTO altaPregunta(PreguntaRequestDTO request) {
        validarCamposComunes(request, true);

        if (!validarPonderaciones(request.getOpciones())) {
            return OperacionPreguntaResponseDTO.builder()
                    .resultado(ResultadoAltaPregunta.PONDERACIONES_INVALIDAS)
                    .mensaje(MSG020_05)
                    .build();
        }

        Factor factor = gestorDeFactores.obtenerFactor(request.getCodigoFactor());
        String nombreNorm = normalizar(request.getNombre());
        String preguntaNorm = normalizar(request.getPregunta());
        String descNorm = normalizarOpcional(request.getDescripcion());

        boolean existeNombre = preguntaDAO.existePorNombreEnFactor(nombreNorm, factor.getCodigo());
        boolean existeTexto = preguntaDAO.existePorPreguntaEnFactor(preguntaNorm, factor.getCodigo());
        if (existeNombre || existeTexto) {
            return OperacionPreguntaResponseDTO.builder()
                    .resultado(ResultadoAltaPregunta.PREGUNTA_DUPLICADA)
                    .mensaje(construirMensajeDuplicada(factor))
                    .build();
        }

        OpcionRespuesta opcionRespuesta = gestorOpcionesDeRespuestas
                .obtenerOpcionDeRespuesta(request.getIdOpcionDeRespuesta());
        Map<Integer, Double> ponderacionPorItem = validarCoincidenciaConItems(
                opcionRespuesta, request.getOpciones());

        Pregunta entidad = new Pregunta();
        entidad.setFactor(factor);
        entidad.setOpcionRespuesta(opcionRespuesta);
        entidad.setNombre(nombreNorm);
        entidad.setPregunta(preguntaNorm);
        entidad.setDescripcion(descNorm);
        entidad.setEstaActiva(true);

        for (ItemOpcion item : opcionRespuesta.getItems()) {
            Opcion op = new Opcion();
            op.setItemOpcion(item);
            op.setPonderacion(ponderacionPorItem.get(item.getIdItemOpcion()));
            op.setEstaActiva(true);
            entidad.agregarOpcion(op);
        }

        Pregunta guardada = preguntaDAO.guardar(entidad);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(), "ALTA", "Pregunta", guardada.getIdPregunta());

        return OperacionPreguntaResponseDTO.builder()
                .resultado(ResultadoAltaPregunta.OK)
                .mensaje("La Pregunta " + guardada.getNombre()
                        + " se ha creado correctamente. ¿Desea cargar otra?")
                .pregunta(aDTO(guardada))
                .build();
    }

    /**
     * CU22: Modificar pregunta existente preservando respuestas históricas (Decisión #5).
     * Competencia y Factor son de solo lectura.
     */
    public OperacionPreguntaResponseDTO modificarPregunta(
            Integer idPregunta, PreguntaRequestDTO request) {
        validarCamposComunes(request, false);

        if (!validarPonderaciones(request.getOpciones())) {
            return OperacionPreguntaResponseDTO.builder()
                    .resultado(ResultadoAltaPregunta.PONDERACIONES_INVALIDAS)
                    .mensaje(MSG020_05)
                    .build();
        }

        Pregunta existente = buscarPreguntaActiva(idPregunta);
        Factor factor = existente.getFactor();

        String nombreNorm = normalizar(request.getNombre());
        String preguntaNorm = normalizar(request.getPregunta());
        String descNorm = normalizarOpcional(request.getDescripcion());

        boolean existeNombre = preguntaDAO.existeOtraPorNombreEnFactor(
                nombreNorm, factor.getCodigo(), idPregunta);
        boolean existeTexto = preguntaDAO.existeOtraPorPreguntaEnFactor(
                preguntaNorm, factor.getCodigo(), idPregunta);
        if (existeNombre || existeTexto) {
            return OperacionPreguntaResponseDTO.builder()
                    .resultado(ResultadoAltaPregunta.PREGUNTA_DUPLICADA)
                    .mensaje(construirMensajeDuplicada(factor))
                    .build();
        }

        OpcionRespuesta nuevaOpcionRespuesta = gestorOpcionesDeRespuestas
                .obtenerOpcionDeRespuesta(request.getIdOpcionDeRespuesta());
        Map<Integer, Double> ponderacionPorItem = validarCoincidenciaConItems(
                nuevaOpcionRespuesta, request.getOpciones());

        existente.setNombre(nombreNorm);
        existente.setPregunta(preguntaNorm);
        existente.setDescripcion(descNorm);

        boolean mismaOpcionRespuesta = existente.getOpcionRespuesta() != null
                && Objects.equals(
                existente.getOpcionRespuesta().getIdOpcionRespuesta(),
                nuevaOpcionRespuesta.getIdOpcionRespuesta());

        if (mismaOpcionRespuesta) {
            // Actualiza ponderaciones sobre las opciones activas actuales
            for (Opcion opActiva : existente.obtenerOpcionesActivas()) {
                Integer idItem = opActiva.getItemOpcion().getIdItemOpcion();
                if (ponderacionPorItem.containsKey(idItem)) {
                    opActiva.setPonderacion(ponderacionPorItem.get(idItem));
                }
            }
        } else {
            // Decisión #5: desactiva las anteriores (no borra para preservar RespuestaCandidato) y agrega nuevas
            for (Opcion opAnterior : existente.getOpciones()) {
                opAnterior.setEstaActiva(false);
            }
            existente.setOpcionRespuesta(nuevaOpcionRespuesta);
            for (ItemOpcion item : nuevaOpcionRespuesta.getItems()) {
                Opcion nueva = new Opcion();
                nueva.setItemOpcion(item);
                nueva.setPonderacion(ponderacionPorItem.get(item.getIdItemOpcion()));
                nueva.setEstaActiva(true);
                existente.agregarOpcion(nueva);
            }
        }

        Pregunta actualizada = preguntaDAO.modificar(existente);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(), "MODIFICACION", "Pregunta", actualizada.getIdPregunta());

        return OperacionPreguntaResponseDTO.builder()
                .resultado(ResultadoAltaPregunta.OK)
                .mensaje(MSG_MODIFICACION_OK)
                .pregunta(aDTO(actualizada))
                .build();
    }

    /** CU23: Baja lógica de pregunta con registro de auditoría. */
    public String bajaPregunta(Integer idPregunta, Integer idUsuario) {
        Pregunta existente = buscarPreguntaActiva(idPregunta);
        preguntaDAO.eliminar(idPregunta);
        existente.setEstaActiva(false);
        gestorDeAuditoria.registrar(idUsuario, "BAJA", "Pregunta", idPregunta);
        return "Los datos de la pregunta " + existente.getNombre()
                + " han sido eliminados del sistema.";
    }

    boolean validarPonderaciones(List<OpcionDTO> opciones) {
        if (opciones == null || opciones.isEmpty()) {
            return false;
        }
        double suma = 0.0;
        for (OpcionDTO op : opciones) {
            if (op == null || op.getPonderacion() == null || op.getPonderacion() < 0.0) {
                return false;
            }
            suma += op.getPonderacion();
        }
        return Math.abs(suma - SUMA_PONDERACIONES_ESPERADA) < TOLERANCIA;
    }

    private void validarCamposComunes(PreguntaRequestDTO request, boolean esAlta) {
        if (request == null) {
            throw new ReglaNegocioException(MSG020_01);
        }
        if (esAlta && request.getCodigoFactor() == null) {
            throw new ReglaNegocioException(MSG020_01);
        }
        if (request.getNombre() == null || request.getNombre().isBlank()
                || request.getPregunta() == null || request.getPregunta().isBlank()
                || request.getIdOpcionDeRespuesta() == null) {
            throw new ReglaNegocioException(MSG020_01);
        }
        if (request.getNombre().trim().length() > 100
                || request.getPregunta().trim().length() > 500
                || (request.getDescripcion() != null && request.getDescripcion().trim().length() > 500)) {
            throw new ReglaNegocioException(MSG020_02);
        }
    }

    private Map<Integer, Double> validarCoincidenciaConItems(
            OpcionRespuesta opcionRespuesta, List<OpcionDTO> opcionesRequest) {
        List<ItemOpcion> itemsEsperados = opcionRespuesta.getItems();
        if (itemsEsperados == null || itemsEsperados.size() < 2) {
            throw new ReglaNegocioException(
                    "La opción de respuesta seleccionada no posee ítems válidos");
        }
        Map<Integer, Double> mapa = new HashMap<>();
        for (OpcionDTO dto : opcionesRequest) {
            if (dto.getIdItemOpcion() == null) {
                throw new ReglaNegocioException("Cada ponderación debe asociarse a un ítem válido");
            }
            mapa.put(dto.getIdItemOpcion(), dto.getPonderacion());
        }
        if (mapa.size() != itemsEsperados.size()
                || itemsEsperados.stream().anyMatch(it -> !mapa.containsKey(it.getIdItemOpcion()))) {
            throw new ReglaNegocioException(
                    "Debe informar una ponderación para cada ítem de la opción de respuesta seleccionada");
        }
        return mapa;
    }

    private Pregunta buscarPreguntaActiva(Integer idPregunta) {
        if (idPregunta == null) {
            throw new ReglaNegocioException("El identificador de la pregunta es obligatorio");
        }
        Pregunta pregunta = preguntaDAO.buscarPorId(idPregunta)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una pregunta con ID " + idPregunta));
        if (!Boolean.TRUE.equals(pregunta.getEstaActiva())) {
            throw new ReglaNegocioException("La pregunta con ID " + idPregunta + " no se encuentra activa");
        }
        return pregunta;
    }

    private String construirMensajeDuplicada(Factor factor) {
        String nomComp = factor.getCompetencia() != null ? factor.getCompetencia().getNombre() : "";
        return "La pregunta realizada ya existe para la competencia "
                + nomComp + " y el factor " + factor.getNombre();
    }

    private String normalizar(String texto) {
        return texto.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizarOpcional(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim().toUpperCase(Locale.ROOT);
    }

    private PreguntaDTO aDTO(Pregunta p) {
        Factor f = p.getFactor();
        Competencia c = f != null ? f.getCompetencia() : null;
        OpcionRespuesta orp = p.getOpcionRespuesta();

        List<OpcionDTO> opcionesDTO = p.obtenerOpcionesActivas().stream()
                .map(op -> OpcionDTO.builder()
                        .idItemOpcion(op.getItemOpcion() != null ? op.getItemOpcion().getIdItemOpcion() : null)
                        .ordenVisualizacion(op.getItemOpcion() != null ? op.getItemOpcion().getOrdenVisualizacion() : null)
                        .descripcion(op.getItemOpcion() != null ? op.getItemOpcion().getDescripcion() : "")
                        .ponderacion(op.getPonderacion())
                        .build())
                .toList();

        return PreguntaDTO.builder()
                .idPregunta(p.getIdPregunta())
                .nombre(p.getNombre())
                .pregunta(p.getPregunta())
                .descripcion(p.getDescripcion())
                .codigoCompetencia(c != null ? c.getCodigo() : null)
                .nombreCompetencia(c != null ? c.getNombre() : null)
                .codigoFactor(f != null ? f.getCodigo() : null)
                .nombreFactor(f != null ? f.getNombre() : null)
                .idOpcionDeRespuesta(orp != null ? orp.getIdOpcionRespuesta() : null)
                .nombreOpcionDeRespuesta(orp != null ? orp.getNombre() : null)
                .opciones(opcionesDTO)
                .build();
    }
}