package com.deso.api.puesto;

import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.ICompetenciaDAO;
import com.deso.api.configuracion.ExcepcionApi;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GestorPuestos {

    private final IPuestoDAO puestoDAO;
    private final ICompetenciaDAO competenciaDAO;

    @Transactional
    public PuestoDTO darDeAltaPuesto(SolicitudAltaPuestoDTO solicitud) {
        if (solicitud.getCodigo() == null || solicitud.getCodigo() <= 0) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "El código del puesto debe ser un número positivo");
        }

        String nombre = normalizarTextoObligatorio(solicitud.getNombre(), "El nombre del puesto es obligatorio");
        String empresa = normalizarTextoObligatorio(solicitud.getNombreEmpresa(), "El nombre de la empresa es obligatorio");
        String descripcion = normalizarTextoObligatorio(solicitud.getDescripcion(), "La descripción del puesto es obligatoria");

        if (solicitud.getCompetencias() == null || solicitud.getCompetencias().isEmpty()) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, "Debe asignar al menos una competencia al puesto");
        }

        if (puestoDAO.buscarPorCodigo(solicitud.getCodigo()).isPresent()) {
            throw new ExcepcionApi(
                    HttpStatus.CONFLICT,
                    "Ya existe un puesto registrado con el código " + solicitud.getCodigo()
            );
        }

        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, null)) {
            throw new ExcepcionApi(
                    HttpStatus.CONFLICT,
                    "Ya existe un puesto activo con el nombre '" + nombre + "' para la empresa '" + empresa + "'"
            );
        }

        Puesto puesto = new Puesto();
        puesto.setCodigo(solicitud.getCodigo());
        puesto.setNombre(nombre);
        puesto.setNombreEmpresa(empresa);
        puesto.setDescripcion(descripcion);
        puesto.setEstaActivo(true);

        Set<Integer> competenciasAsignadas = new HashSet<>();

        for (CompetenciaPuestoSolicitudDTO item : solicitud.getCompetencias()) {
            Double puntaje = item.getPuntajeMinimo();
            if (puntaje == null || puntaje < 0.0 || puntaje > 10.0) {
                throw new ExcepcionApi(
                        HttpStatus.BAD_REQUEST,
                        "El puntaje mínimo de cada competencia debe estar entre 0 y 10"
                );
            }

            Competencia competencia = buscarCompetenciaActiva(item);

            if (!competenciasAsignadas.add(competencia.getIdCompetencia())) {
                throw new ExcepcionApi(
                        HttpStatus.BAD_REQUEST,
                        "La competencia '" + competencia.getNombre() + "' está repetida en el puesto"
                );
            }

            PuestoCompetencia relacion = new PuestoCompetencia();
            relacion.setCompetencia(competencia);
            relacion.setPuntajeMinimo(puntaje);
            puesto.agregarCompetencia(relacion);
        }

        Puesto guardado = puestoDAO.guardar(puesto);
        return convertirADto(guardado);
    }

    @Transactional(readOnly = true)
    public List<PuestoDTO> buscarPuestos(String codigo, String nombre, String empresa) {
        return puestoDAO.buscarPorFiltros(
                        normalizarFiltro(codigo),
                        normalizarFiltro(nombre),
                        normalizarFiltro(empresa)
                )
                .stream()
                .map(this::convertirADto)
                .toList();
    }

    @Transactional(readOnly = true)
    public PuestoDTO buscarPorCodigo(Integer codigo) {
        Puesto puesto = puestoDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new ExcepcionApi(
                        HttpStatus.NOT_FOUND,
                        "No existe un puesto con el código " + codigo
                ));
        return convertirADto(puesto);
    }

    @Transactional(readOnly = true)
    public List<String> listarEmpresasActivas() {
        return puestoDAO.buscarEmpresasActivas();
    }

    private Competencia buscarCompetenciaActiva(CompetenciaPuestoSolicitudDTO item) {
        Competencia competencia;
        if (item.getIdCompetencia() != null) {
            competencia = competenciaDAO.buscarPorId(item.getIdCompetencia())
                    .orElseThrow(() -> new ExcepcionApi(
                            HttpStatus.NOT_FOUND,
                            "No existe una competencia con el ID " + item.getIdCompetencia()
                    ));
        } else if (item.getCodigoCompetencia() != null) {
            competencia = competenciaDAO.buscarPorCodigo(item.getCodigoCompetencia())
                    .orElseThrow(() -> new ExcepcionApi(
                            HttpStatus.NOT_FOUND,
                            "No existe una competencia con el código " + item.getCodigoCompetencia()
                    ));
        } else {
            throw new ExcepcionApi(
                    HttpStatus.BAD_REQUEST,
                    "Debe indicar idCompetencia o codigoCompetencia para cada competencia"
            );
        }

        if (!Boolean.TRUE.equals(competencia.getEstaActivo())) {
            throw new ExcepcionApi(
                    HttpStatus.BAD_REQUEST,
                    "La competencia '" + competencia.getNombre() + "' no se encuentra activa"
            );
        }
        return competencia;
    }

    private PuestoDTO convertirADto(Puesto puesto) {
        List<CompetenciaPuestoDTO> competenciasDto = puesto.getCompetencias().stream()
                .map(pc -> CompetenciaPuestoDTO.builder()
                        .idCompetencia(pc.getCompetencia().getIdCompetencia())
                        .codigoCompetencia(pc.getCompetencia().getCodigo())
                        .nombreCompetencia(pc.getCompetencia().getNombre())
                        .puntajeMinimo(pc.getPuntajeMinimo())
                        .build())
                .toList();

        return PuestoDTO.builder()
                .idPuesto(puesto.getIdPuesto())
                .codigo(puesto.getCodigo())
                .nombre(puesto.getNombre())
                .nombreEmpresa(puesto.getNombreEmpresa())
                .descripcion(puesto.getDescripcion())
                .estaActivo(puesto.getEstaActivo())
                .competencias(competenciasDto)
                .build();
    }

    private String normalizarTextoObligatorio(String valor, String mensajeError) {
        if (valor == null || valor.isBlank()) {
            throw new ExcepcionApi(HttpStatus.BAD_REQUEST, mensajeError);
        }
        return valor.trim().toUpperCase();
    }

    private String normalizarFiltro(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }
        return texto.trim();
    }
}