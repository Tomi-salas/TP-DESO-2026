package com.deso.api.factor;

import com.deso.api.competencia.Competencia;
import com.deso.api.competencia.GestorDeCompetencias;
import com.deso.api.excepciones.RecursoNoEncontradoException;
import com.deso.api.excepciones.ReglaNegocioException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class GestorDeFactores {

    private final IFactorDAO factorDAO;
    private final GestorDeCompetencias gestorDeCompetencias;

    public GestorDeFactores(IFactorDAO factorDAO, GestorDeCompetencias gestorDeCompetencias) {
        this.factorDAO = factorDAO;
        this.gestorDeCompetencias = gestorDeCompetencias;
    }

    public FactorDTO darDeAltaFactor(FactorRequestDTO request) {
        if (request == null) {
            throw new ReglaNegocioException("Los datos del factor son obligatorios");
        }
        if (request.getCodigoCompetencia() == null) {
            throw new ReglaNegocioException("La competencia asociada es obligatoria");
        }
        if (request.getCodigo() == null) {
            throw new ReglaNegocioException("El codigo del factor es obligatorio");
        }
        if (request.getNombre() == null || request.getNombre().isBlank()) {
            throw new ReglaNegocioException("El nombre del factor es obligatorio");
        }
        if (request.getDescripcion() == null || request.getDescripcion().isBlank()) {
            throw new ReglaNegocioException("La descripcion del factor es obligatoria");
        }
        if (request.getNroOrden() == null || request.getNroOrden() <= 0) {
            throw new ReglaNegocioException("El numero de orden debe ser mayor a 0");
        }

        Competencia competencia = gestorDeCompetencias
                .obtenerCompetenciaActivaPorCodigo(request.getCodigoCompetencia());

        String nombreNormalizado = request.getNombre().trim().toUpperCase();
        String descripcionNormalizada = request.getDescripcion().trim().toUpperCase();

        if (factorDAO.buscarPorCodigo(request.getCodigo()).isPresent()) {
            throw new ReglaNegocioException(
                    "Ya existe un factor registrado con el codigo " + request.getCodigo());
        }

        if (factorDAO.existeNombreActivoEnCompetencia(
                nombreNormalizado, competencia.getCodigo(), null)) {
            throw new ReglaNegocioException(
                    "Ya existe un factor activo con el nombre " + nombreNormalizado
                            + " en la competencia " + competencia.getNombre());
        }

        if (factorDAO.existeOrdenActivoEnCompetencia(
                competencia.getCodigo(), request.getNroOrden(), null)) {
            throw new ReglaNegocioException(
                    "Ya existe un factor activo con el orden " + request.getNroOrden()
                            + " en la competencia " + competencia.getNombre());
        }

        Factor entidad = new Factor();
        entidad.setCompetencia(competencia);
        entidad.setCodigo(request.getCodigo());
        entidad.setNombre(nombreNormalizado);
        entidad.setDescripcion(descripcionNormalizada);
        entidad.setNroOrden(request.getNroOrden());
        entidad.setEstaActivo(true);

        Factor guardado = factorDAO.guardar(entidad);
        return aDTO(guardado);
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactoresPorCompetencia(Integer codigoCompetencia) {
        Competencia competencia = gestorDeCompetencias
                .obtenerCompetenciaActivaPorCodigo(codigoCompetencia);
        return factorDAO.buscarPorCompetencia(competencia.getCodigo()).stream()
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FactorDTO> buscarFactores(String filtroNombre, Integer codigoCompetencia) {
        String nombreCompetencia = null;
        if (codigoCompetencia != null) {
            nombreCompetencia = gestorDeCompetencias
                    .obtenerCompetenciaActivaPorCodigo(codigoCompetencia)
                    .getNombre();
        }
        return factorDAO.buscarPorFiltros(nombreCompetencia, filtroNombre).stream()
                .map(this::aDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public Factor obtenerFactor(Integer codigoFactor) {
        Factor factor = factorDAO.buscarPorCodigo(codigoFactor)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un factor con el codigo " + codigoFactor));
        if (!Boolean.TRUE.equals(factor.getEstaActivo())) {
            throw new ReglaNegocioException(
                    "El factor con codigo " + codigoFactor + " no se encuentra activo");
        }
        return factor;
    }

    private FactorDTO aDTO(Factor f) {
        long cantPreguntas = (f.getIdFactor() != null)
                ? factorDAO.contarPreguntasActivas(f.getIdFactor())
                : 0L;
        Competencia comp = f.getCompetencia();
        return FactorDTO.builder()
                .idFactor(f.getIdFactor())
                .codigo(f.getCodigo())
                .nombre(f.getNombre())
                .descripcion(f.getDescripcion())
                .codigoCompetencia(comp != null ? comp.getCodigo() : null)
                .nombreCompetencia(comp != null ? comp.getNombre() : null)
                .nroOrden(f.getNroOrden())
                .cantidadPreguntas(cantPreguntas)
                .estaActivo(f.getEstaActivo())
                .build();
    }
}