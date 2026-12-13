package com.deso.api.factor;

import com.deso.api.auditoria.GestorDeAuditoria;
import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.GestorDeCompetencias;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import com.deso.api.factor.dto.FactorDTO;
import com.deso.api.factor.dto.FactorRequestDTO;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestor de lógica de negocio para la administración y consulta de Factores (CU16 / CU17).
 */
@Service
public class GestorDeFactores {

    private final IFactorDAO factorDAO;
    private final GestorDeCompetencias gestorDeCompetencias;
    private final GestorDeAuditoria gestorDeAuditoria;

    public GestorDeFactores(
            IFactorDAO factorDAO,
            GestorDeCompetencias gestorDeCompetencias,
            GestorDeAuditoria gestorDeAuditoria) {
        this.factorDAO = factorDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
        this.gestorDeAuditoria = gestorDeAuditoria;
    }

    @Transactional
    public FactorDTO darDeAltaFactor(FactorRequestDTO request) {
        if (request == null) {
            throw new ReglaNegocioException("Los datos del factor son obligatorios.");
        }
        if (request.getCodigoCompetencia() == null) {
            throw new ReglaNegocioException("El código de competencia es obligatorio.");
        }
        if (request.getCodigo() == null) {
            throw new ReglaNegocioException("El código del factor es obligatorio.");
        }
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ReglaNegocioException("El nombre del factor es obligatorio.");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ReglaNegocioException("La descripción del factor es obligatoria.");
        }
        if (request.getNroOrden() == null || request.getNroOrden() <= 0) {
            throw new ReglaNegocioException("El número de orden debe ser mayor a cero.");
        }

        Competencia competencia = gestorDeCompetencias
                .obtenerCompetenciaActivaPorCodigo(request.getCodigoCompetencia());

        if (factorDAO.buscarPorCodigo(request.getCodigo()).isPresent()) {
            throw new ReglaNegocioException("Ya existe un factor con el código " + request.getCodigo() + ".");
        }

        String nombreNormalizado = normalizarTexto(request.getNombre());
        if (factorDAO.existeNombreActivoEnCompetencia(nombreNormalizado, competencia.getCodigo(), null)) {
            throw new ReglaNegocioException(
                    "Ya existe un factor activo con ese nombre para la competencia indicada.");
        }

        if (factorDAO.existeOrdenActivoEnCompetencia(competencia.getCodigo(), request.getNroOrden(), null)) {
            throw new ReglaNegocioException(
                    "Ya existe un factor activo con ese número de orden para la competencia indicada.");
        }

        Factor factor = new Factor();
        factor.setCompetencia(competencia);
        factor.setCodigo(request.getCodigo());
        factor.setNombre(nombreNormalizado);
        factor.setDescripcion(normalizarTexto(request.getDescripcion()));
        factor.setNroOrden(request.getNroOrden());
        factor.setEstaActivo(true);

        Factor guardado = factorDAO.guardar(factor);
        gestorDeAuditoria.registrar(
                request.getIdUsuario(), "ALTA", "Factor", guardado.getIdFactor());
        return mapearADTO(guardado);
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactoresPorCompetencia(Integer codigoCompetencia) {
        gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(codigoCompetencia);
        return factorDAO.buscarPorCompetencia(codigoCompetencia).stream()
                .map(this::mapearADTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactores(String filtroNombre, Integer codigoCompetencia) {
        List<Factor> encontrados;

        if (codigoCompetencia != null) {
            // Valida competencia activa y filtra por código exacto para evitar cruces por LIKE en nombre
            gestorDeCompetencias.obtenerCompetenciaActivaPorCodigo(codigoCompetencia);
            List<Factor> deCompetencia = factorDAO.buscarPorCompetencia(codigoCompetencia);

            if (filtroNombre != null && !filtroNombre.isBlank()) {
                String filtroNorm = normalizarTexto(filtroNombre);
                encontrados = deCompetencia.stream()
                        .filter(f -> f.getNombre() != null
                                && f.getNombre().toUpperCase(Locale.ROOT).contains(filtroNorm))
                        .toList();
            } else {
                encontrados = deCompetencia;
            }
        } else {
            encontrados = factorDAO.buscarPorFiltros(null, filtroNombre);
        }

        return encontrados.stream()
                .map(this::mapearADTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Factor obtenerFactor(Integer codigoFactor) {
        Factor factor = factorDAO.buscarPorCodigo(codigoFactor)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró el factor con código " + codigoFactor));
        if (Boolean.FALSE.equals(factor.getEstaActivo())) {
            throw new ReglaNegocioException("El factor se encuentra inactivo.");
        }
        return factor;
    }

    private FactorDTO mapearADTO(Factor f) {
        long cantidadPreguntas = f.getIdFactor() != null
                ? factorDAO.contarPreguntasActivas(f.getIdFactor())
                : 0L;

        return FactorDTO.builder()
                .idFactor(f.getIdFactor())
                .codigo(f.getCodigo())
                .nombre(f.getNombre())
                .descripcion(f.getDescripcion())
                .nroOrden(f.getNroOrden())
                .estaActivo(f.getEstaActivo())
                .codigoCompetencia(f.getCompetencia() != null ? f.getCompetencia().getCodigo() : null)
                .nombreCompetencia(f.getCompetencia() != null ? f.getCompetencia().getNombre() : null)
                .cantidadPreguntas(cantidadPreguntas)
                .build();
    }

    private String normalizarTexto(String texto) {
        return texto.trim().toUpperCase(Locale.ROOT);
    }
}