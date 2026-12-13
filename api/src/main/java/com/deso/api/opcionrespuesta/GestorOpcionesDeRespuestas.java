package com.deso.api.opcionrespuesta;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.opcionrespuesta.dto.ItemOpcionDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaRequestDTO;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio para Opciones de Respuesta (CU24, CU29, CU30 y CU31).
 */
@Service
public class GestorOpcionesDeRespuestas {

    private final IOpcionRespuestaDAO opcionRespuestaDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    public GestorOpcionesDeRespuestas(
            IOpcionRespuestaDAO opcionRespuestaDAO,
            GestorDeAuditoria gestorDeAuditoria) {
        this.opcionRespuestaDAO = opcionRespuestaDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    @Transactional
    public OpcionRespuestaDTO darDeAltaOpcion(OpcionRespuestaRequestDTO request) {
        if (request == null || request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ReglaNegocioException("El nombre de la opción de respuesta es obligatorio.");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ReglaNegocioException("La descripción de la opción de respuesta es obligatoria.");
        }

        String nombreNormalizado = normalizarTexto(request.getNombre());
        if (opcionRespuestaDAO.existeNombreActivo(nombreNormalizado, null)) {
            throw new ReglaNegocioException("Ya existe una opción de respuesta activa con ese nombre.");
        }

        List<ItemOpcion> itemsValidados = construirItemsNuevos(request.getItems());

        OpcionRespuesta entidad = new OpcionRespuesta();
        entidad.setNombre(nombreNormalizado);
        entidad.setDescripcion(normalizarTexto(request.getDescripcion()));
        entidad.setEstaActiva(true);
        for (ItemOpcion item : itemsValidados) {
            entidad.agregarItem(item);
        }

        OpcionRespuesta guardada = opcionRespuestaDAO.guardar(entidad);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(),
                "ALTA",
                "OpcionDeRespuesta",
                guardada.getIdOpcionRespuesta());
        return mapearADTO(guardada);
    }

    @Transactional
    public OpcionRespuestaDTO modificarOpcion(Integer idOpcionRespuesta, OpcionRespuestaRequestDTO request) {
        if (request == null) {
            throw new ReglaNegocioException("Los datos de modificación son obligatorios.");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ReglaNegocioException("La descripción de la opción de respuesta es obligatoria.");
        }

        OpcionRespuesta existente = obtenerOpcionDeRespuesta(idOpcionRespuesta);
        long usos = opcionRespuestaDAO.contarUsos(idOpcionRespuesta);
        boolean estructuraBloqueada = usos > 0;

        // CU30: el nombre no se modifica una vez creada la opción de respuesta
        existente.setDescripcion(normalizarTexto(request.getDescripcion()));

        if (estructuraBloqueada) {
            actualizarItemsBloqueadosInPlace(request.getItems(), existente);
        } else {
            List<ItemOpcion> nuevosItems = construirItemsNuevos(request.getItems());
            existente.getItems().clear();
            for (ItemOpcion item : nuevosItems) {
                existente.agregarItem(item);
            }
        }

        OpcionRespuesta actualizada = opcionRespuestaDAO.modificar(existente);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(),
                "MODIFICACION",
                "OpcionDeRespuesta",
                actualizada.getIdOpcionRespuesta());
        return mapearADTO(actualizada);
    }

    @Transactional
    public void darDeBajaOpcion(Integer idOpcionRespuesta) {
        darDeBajaOpcion(idOpcionRespuesta, null);
    }

    @Transactional
    public void darDeBajaOpcion(Integer idOpcionRespuesta, Integer idUsuario) {
        OpcionRespuesta existente = obtenerOpcionDeRespuesta(idOpcionRespuesta);
        if (Boolean.TRUE.equals(opcionRespuestaDAO.estaEnUso(idOpcionRespuesta))) {
            throw new ReglaNegocioException(
                    "La opción de respuesta " + existente.getNombre()
                            + " está siendo usada en la base de datos y no puede eliminarse");
        }
        opcionRespuestaDAO.eliminar(idOpcionRespuesta);
        existente.setEstaActiva(false);
        gestorDeAuditoria.registrar(
                idUsuario, "BAJA", "OpcionDeRespuesta", idOpcionRespuesta);
    }

    @Transactional(readOnly = true)
    public OpcionRespuesta obtenerOpcionDeRespuesta(Integer idOpcionRespuesta) {
        OpcionRespuesta opcion = opcionRespuestaDAO.buscarPorId(idOpcionRespuesta)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró la opción de respuesta con ID " + idOpcionRespuesta));
        if (Boolean.FALSE.equals(opcion.getEstaActiva())) {
            throw new ReglaNegocioException("La opción de respuesta se encuentra inactiva.");
        }
        return opcion;
    }
    @Transactional(readOnly = true)
    public OpcionRespuestaDTO buscarOpcionPorId(Integer idOpcionRespuesta) {
        return mapearADTO(obtenerOpcionDeRespuesta(idOpcionRespuesta));
    }
    @Transactional(readOnly = true)
    public List<OpcionRespuestaDTO> buscarOpciones(String filtroNombre) {
        List<OpcionRespuesta> encontradas = opcionRespuestaDAO.buscarPorNombre(filtroNombre);
        return encontradas.stream()
                .map(this::mapearADTO)
                .toList();
    }

    private List<ItemOpcion> construirItemsNuevos(List<ItemOpcionDTO> itemsRequest) {
        List<ItemOpcionDTO> ordenados = validarYOrdenarBase(itemsRequest);
        List<ItemOpcion> resultado = new ArrayList<>();

        for (int i = 0; i < ordenados.size(); i++) {
            ItemOpcionDTO dto = ordenados.get(i);
            ItemOpcion item = new ItemOpcion();
            item.setOrdenVisualizacion(dto.getOrdenVisualizacion());
            item.setDescripcion(normalizarTexto(dto.getDescripcion()));
            resultado.add(item);
        }

        return resultado;
    }

    private void actualizarItemsBloqueadosInPlace(List<ItemOpcionDTO> itemsRequest, OpcionRespuesta existente) {
        List<ItemOpcionDTO> ordenados = validarYOrdenarBase(itemsRequest);

        List<ItemOpcion> itemsExistentes = existente.getItems() == null ? List.of() : existente.getItems();
        if (ordenados.size() != itemsExistentes.size()) {
            throw new ReglaNegocioException(
                    "No se puede modificar la cantidad de ítems porque la opción ya está en uso.");
        }

        Map<Integer, ItemOpcion> porId = new HashMap<>();
        for (ItemOpcion actual : itemsExistentes) {
            if (actual.getIdItemOpcion() != null) {
                porId.put(actual.getIdItemOpcion(), actual);
            }
        }

        Set<Integer> idsUsados = new HashSet<>();
        for (ItemOpcionDTO dto : ordenados) {
            Integer idItem = dto.getIdItemOpcion();
            if (idItem == null) {
                throw new ReglaNegocioException(
                        "Cada ítem debe indicar su ID existente cuando la estructura está bloqueada.");
            }
            ItemOpcion entidadItem = porId.get(idItem);
            if (entidadItem == null || !idsUsados.add(idItem)) {
                throw new ReglaNegocioException("El ID de ítem no es válido para esta opción.");
            }
            entidadItem.setOrdenVisualizacion(dto.getOrdenVisualizacion());
            entidadItem.setDescripcion(normalizarTexto(dto.getDescripcion()));
        }
    }

    private List<ItemOpcionDTO> validarYOrdenarBase(List<ItemOpcionDTO> itemsRequest) {
        if (itemsRequest == null || itemsRequest.size() < 2) {
            throw new ReglaNegocioException("Debe informar al menos dos ítems de respuesta.");
        }

        List<ItemOpcionDTO> ordenados = itemsRequest.stream()
                .sorted(Comparator.comparing(
                        ItemOpcionDTO::getOrdenVisualizacion,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        Set<String> descripcionesVistas = new HashSet<>();
        for (int i = 0; i < ordenados.size(); i++) {
            ItemOpcionDTO dto = ordenados.get(i);
            Integer orden = dto.getOrdenVisualizacion();
            if (orden == null || orden <= 0 || orden != i + 1) {
                throw new ReglaNegocioException(
                        "El orden de visualización debe ser consecutivo empezando en 1.");
            }
            if (dto.getDescripcion() == null || dto.getDescripcion().isBlank()) {
                throw new ReglaNegocioException("Cada ítem debe tener una descripción válida.");
            }

            String descNormalizada = normalizarTexto(dto.getDescripcion());
            if (!descripcionesVistas.add(descNormalizada)) {
                throw new ReglaNegocioException(
                        "No se permiten ítems con descripciones repetidas: " + descNormalizada);
            }
        }

        return ordenados;
    }

    private OpcionRespuestaDTO mapearADTO(OpcionRespuesta opcion) {
        Integer id = opcion.getIdOpcionRespuesta();
        long cantidadPreguntas = id != null ? opcionRespuestaDAO.contarPreguntasActivas(id) : 0L;
        long usos = id != null ? opcionRespuestaDAO.contarUsos(id) : 0L;
        boolean bloqueada = usos > 0;

        List<ItemOpcionDTO> itemDTOs = opcion.getItems() == null
                ? List.of()
                : opcion.getItems().stream()
                .sorted(Comparator.comparing(
                        ItemOpcion::getOrdenVisualizacion,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(it -> ItemOpcionDTO.builder()
                        .idItemOpcion(it.getIdItemOpcion())
                        .ordenVisualizacion(it.getOrdenVisualizacion())
                        .descripcion(it.getDescripcion())
                        .build())
                .toList();

        return OpcionRespuestaDTO.builder()
                .idOpcionRespuesta(id)
                .nombre(opcion.getNombre())
                .descripcion(opcion.getDescripcion())
                .estaActiva(opcion.getEstaActiva())
                .estructuraBloqueada(bloqueada)
                .cantidadPreguntas(cantidadPreguntas)
                .items(itemDTOs)
                .build();
    }

    private String normalizarTexto(String texto) {
        return texto.trim().toUpperCase(Locale.ROOT);
    }


}
