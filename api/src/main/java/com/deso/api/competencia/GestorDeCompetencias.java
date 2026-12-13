package com.deso.api.competencia;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.competencia.dto.CompetenciaRequestDTO;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio para la administración y consulta de Competencias (CU12 / CU13).
 */
@Service
@Transactional
public class GestorDeCompetencias {

    private final ICompetenciaDAO competenciaDAO;
    private final GestorDeAuditoria gestorDeAuditoria;

    public GestorDeCompetencias(
            ICompetenciaDAO competenciaDAO,
            GestorDeAuditoria gestorDeAuditoria) {
        this.competenciaDAO = competenciaDAO;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    public CompetenciaDTO darDeAltaCompetencia(CompetenciaRequestDTO request) {
        if (request == null) {
            throw new ReglaNegocioException("Los datos de la competencia son obligatorios");
        }
        if (request.getCodigo() == null) {
            throw new ReglaNegocioException("El codigo de la competencia es obligatorio");
        }
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ReglaNegocioException("El nombre de la competencia es obligatorio");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ReglaNegocioException("La descripcion de la competencia es obligatoria");
        }

        String nombreNormalizado = request.getNombre().trim().toUpperCase();
        String descripcionNormalizada = request.getDescripcion().trim().toUpperCase();

        // Fallback seguro por si en el JSON vino "tipo": null
        TipoCompetencia tipoFinal = (request.getTipo() != null)
                ? request.getTipo()
                : TipoCompetencia.TECNICA;

        if (competenciaDAO.buscarPorCodigo(request.getCodigo()).isPresent()) {
            throw new ReglaNegocioException(
                    "Ya existe una competencia registrada con el codigo " + request.getCodigo());
        }

        if (competenciaDAO.existeNombreActivo(nombreNormalizado, null)) {
            throw new ReglaNegocioException(
                    "Ya existe una competencia activa con el nombre " + nombreNormalizado);
        }

        Competencia entidad = new Competencia();
        entidad.setCodigo(request.getCodigo());
        entidad.setNombre(nombreNormalizado);
        entidad.setDescripcion(descripcionNormalizada);
        entidad.setTipo(tipoFinal);
        entidad.setEstaActivo(true);

        Competencia guardada = competenciaDAO.guardar(entidad);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(), "ALTA", "Competencia", guardada.getIdCompetencia());
        return aDTO(guardada);
    }

    @Transactional(readOnly = true)
    public List<CompetenciaDTO> buscarCompetencias(String filtroNombre) {
        return competenciaDAO.buscarPorNombre(filtroNombre).stream()
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Competencia obtenerCompetenciaActivaPorCodigo(Integer codigo) {
        Competencia competencia = competenciaDAO.buscarPorCodigo(codigo)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una competencia con el codigo " + codigo));
        if (!Boolean.TRUE.equals(competencia.getEstaActivo())) {
            throw new ReglaNegocioException(
                    "La competencia con codigo " + codigo + " no se encuentra activa");
        }
        return competencia;
    }

    @Transactional(readOnly = true)
    public CompetenciaDTO buscarCompetenciaPorCodigo(Integer codigo) {
        return aDTO(obtenerCompetenciaActivaPorCodigo(codigo));
    }

    private CompetenciaDTO aDTO(Competencia c) {
        return CompetenciaDTO.builder()
                .idCompetencia(c.getIdCompetencia())
                .codigo(c.getCodigo())
                .nombre(c.getNombre())
                .descripcion(c.getDescripcion())
                .tipo(c.getTipo())
                .estaActivo(c.getEstaActivo())
                .build();
    }
}