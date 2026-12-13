package com.deso.api.puesto;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.ICompetenciaDAO;
import com.deso.api.excepciones.ConflictoNegocioException;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.puesto.dto.CompetenciaPuestoDTO;
import com.deso.api.puesto.dto.CompetenciaPuestoSolicitudDTO;
import com.deso.api.puesto.dto.PuestoDTO;
import com.deso.api.puesto.dto.SolicitudAltaPuestoDTO;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor del CU09 encargado del alta de puestos o funciones con sus competencias requeridas,
 * auditoría en {@code registro_auditoria} y consulta de puestos activos.
 */
@Service
@RequiredArgsConstructor
public class GestorPuestos {

    private final IPuestoDAO puestoDAO;
    private final ICompetenciaDAO competenciaDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    /**
     * Registra un nuevo puesto activo validando unicidad de código, unicidad de nombre
     * dentro de la misma empresa, competencias activas sin duplicados y puntajes entre 0 y 10.
     *
     * @param solicitud datos del puesto y sus competencias requeridas
     * @return puesto creado con sus competencias asociadas
     */
    @Transactional
    public PuestoDTO darDeAltaPuesto(SolicitudAltaPuestoDTO solicitud) {
        if (solicitud.getCodigo() == null || solicitud.getCodigo() <= 0) {
            throw new ReglaNegocioException("El código del puesto debe ser un número positivo");
        }

        String nombre = normalizarTextoObligatorio(
                solicitud.getNombre(), "El nombre del puesto es obligatorio");
        String empresa = normalizarTextoObligatorio(
                solicitud.getNombreEmpresa(), "El nombre de la empresa es obligatorio");
        String descripcion = normalizarTextoObligatorio(
                solicitud.getDescripcion(), "La descripción del puesto es obligatoria");

        if (solicitud.getCompetencias() == null || solicitud.getCompetencias().isEmpty()) {
            throw new ReglaNegocioException("Debe asignar al menos una competencia al puesto");
        }

        if (puestoDAO.buscarPorCodigo(solicitud.getCodigo()).isPresent()) {
            throw new ConflictoNegocioException(
                    "Ya existe un puesto registrado con el código " + solicitud.getCodigo()
            );
        }

        if (puestoDAO.existeNombreActivoEnEmpresa(nombre, empresa, null)) {
            throw new ConflictoNegocioException(
                    "Ya existe un puesto activo con el nombre '" + nombre
                            + "' para la empresa '" + empresa + "'"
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
                throw new ReglaNegocioException(
                        "El puntaje mínimo de cada competencia debe estar entre 0 y 10"
                );
            }

            Competencia competencia = buscarCompetenciaActiva(item);

            if (!competenciasAsignadas.add(competencia.getIdCompetencia())) {
                throw new ReglaNegocioException(
                        "La competencia '" + competencia.getNombre() + "' está repetida en el puesto"
                );
            }

            PuestoCompetencia relacion = new PuestoCompetencia();
            relacion.setCompetencia(competencia);
            relacion.setPuntajeMinimo(puntaje);
            puesto.agregarCompetencia(relacion);
        }

        Puesto guardado = puestoDAO.guardar(puesto);
        gestorDeAuditoria.registrar(
                solicitud.getIdUsuario(), "ALTA", "Puesto", guardado.getIdPuesto());

        return convertirADto(guardado);
    }

    /**
     * Busca puestos activos aplicando filtros opcionales por código, nombre y empresa.
     *
     * @param codigo filtro por código de puesto
     * @param nombre filtro parcial por nombre de puesto
     * @param empresa filtro parcial por nombre de empresa
     * @return lista de puestos coincidentes
     */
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

    /**
     * Obtiene un puesto activo por su código único.
     *
     * @param codigo código del puesto
     * @return datos del puesto encontrado
     */
    @Transactional(readOnly = true)
    public PuestoDTO buscarPorCodigo(Integer codigo) {
        Puesto puesto = puestoDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un puesto con el código " + codigo
                ));
        return convertirADto(puesto);
    }

    /**
     * Lista los nombres de empresas que poseen puestos activos registrados.
     *
     * @return lista de nombres de empresas activas
     */
    @Transactional(readOnly = true)
    public List<String> listarEmpresasActivas() {
        return puestoDAO.buscarEmpresasActivas();
    }

    private Competencia buscarCompetenciaActiva(CompetenciaPuestoSolicitudDTO item) {
        Competencia competencia;
        if (item.getIdCompetencia() != null) {
            competencia = competenciaDAO.buscarPorId(item.getIdCompetencia())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe una competencia con el ID " + item.getIdCompetencia()
                    ));
        } else if (item.getCodigoCompetencia() != null) {
            competencia = competenciaDAO.buscarPorCodigo(item.getCodigoCompetencia())
                    .orElseThrow(() -> new RecursoNoEncontradoException(
                            "No existe una competencia con el código " + item.getCodigoCompetencia()
                    ));
        } else {
            throw new ReglaNegocioException(
                    "Debe indicar idCompetencia o codigoCompetencia para cada competencia"
            );
        }

        if (!Boolean.TRUE.equals(competencia.getEstaActivo())) {
            throw new ReglaNegocioException(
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
            throw new ReglaNegocioException(mensajeError);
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