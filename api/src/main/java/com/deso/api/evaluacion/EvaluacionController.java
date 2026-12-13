package com.deso.api.evaluacion;

import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.evaluacion.dto.CandidatoParaEvaluarDTO;
import com.deso.api.evaluacion.dto.ClavesCandidatoDTO;
import com.deso.api.evaluacion.dto.EvaluacionCreadaDTO;
import com.deso.api.evaluacion.dto.ExportarClavesRequestDTO;
import com.deso.api.evaluacion.dto.GenerarEvaluacionRequestDTO;
import com.deso.api.evaluacion.dto.LegajosCandidatosRequestDTO;
import com.deso.api.evaluacion.dto.PuestoEvaluacionDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST del CU25 — Evaluar Candidatos.
 */
@RestController
@RequestMapping("/api/evaluaciones")
@Tag(name = "Evaluaciones (CU25)", description = "Búsqueda de candidatos, validación de puestos, generación de evaluaciones y exportación Excel")
public class EvaluacionController {

    private static final MediaType EXCEL_XLS =
            MediaType.parseMediaType("application/vnd.ms-excel");

    private final GestorDeEvaluaciones gestorDeEvaluaciones;

    public EvaluacionController(GestorDeEvaluaciones gestorDeEvaluaciones) {
        this.gestorDeEvaluaciones = gestorDeEvaluaciones;
    }

    @GetMapping("/candidatos")
    @Operation(summary = "Buscar candidatos activos para evaluar (criterio contiene)")
    public ResponseEntity<List<CandidatoParaEvaluarDTO>> buscarCandidatos(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nroCandidato) {
        return ResponseEntity.ok(
                gestorDeEvaluaciones.buscarCandidatosParaEvaluar(nombre, apellido, nroCandidato));
    }

    @PostMapping("/candidatos/verificar-activos")
    @Operation(summary = "Verificar cuáles candidatos seleccionados ya tienen un cuestionario activo o en proceso")
    public ResponseEntity<List<CandidatoParaEvaluarDTO>> verificarCuestionariosActivos(
            @RequestBody LegajosCandidatosRequestDTO request) {
        return ResponseEntity.ok(
                gestorDeEvaluaciones.verificarCuestionariosActivos(
                        request != null ? request.getLegajos() : List.of()));
    }

    @GetMapping("/puestos")
    @Operation(summary = "Listar puestos activos con sus competencias para seleccionar en CU25")
    public ResponseEntity<List<PuestoEvaluacionDTO>> obtenerPuestos() {
        return ResponseEntity.ok(gestorDeEvaluaciones.obtenerPuestos());
    }

    @GetMapping("/puestos/{codigoPuesto}")
    @Operation(summary = "Obtener detalle de un puesto activo y sus puntajes mínimos por competencia")
    public ResponseEntity<PuestoEvaluacionDTO> seleccionarPuesto(
            @PathVariable Integer codigoPuesto) {
        return ResponseEntity.ok(gestorDeEvaluaciones.seleccionarPuesto(codigoPuesto));
    }

    @GetMapping("/puestos/{codigoPuesto}/competencias-no-evaluables")
    @Operation(summary = "Obtener las competencias del puesto que NO cumplen la condición de evaluabilidad")
    public ResponseEntity<List<CompetenciaDTO>> verificarCompetenciasEvaluables(
            @PathVariable Integer codigoPuesto) {
        return ResponseEntity.ok(
                gestorDeEvaluaciones.verificarCompetenciasEvaluables(codigoPuesto));
    }

    @PostMapping("/claves")
    @Operation(summary = "Generar vista previa de claves alfanuméricas únicas de 8 caracteres (sin persistir)")
    public ResponseEntity<List<ClavesCandidatoDTO>> generarClaves(
            @RequestBody LegajosCandidatosRequestDTO request) {
        return ResponseEntity.ok(
                gestorDeEvaluaciones.generarClaves(
                        request != null ? request.getLegajos() : List.of()));
    }

    @PostMapping
    @Operation(summary = "Confirmar y persistir la evaluación junto con los cuestionarios en estado ACTIVO")
    public ResponseEntity<EvaluacionCreadaDTO> generarEvaluacion(
            @Valid @RequestBody GenerarEvaluacionRequestDTO request) {
        EvaluacionCreadaDTO creada = gestorDeEvaluaciones.generarEvaluacion(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PostMapping("/exportar-excel")
    @Operation(summary = "Exportar a archivo Excel (.xls) la lista de candidatos evaluados con sus claves")
    public ResponseEntity<byte[]> exportarExcel(
            @Valid @RequestBody ExportarClavesRequestDTO request) {
        byte[] contenido = gestorDeEvaluaciones.exportarListaCandidatosConClaves(
                request != null ? request.getClaves() : List.of());
        String nombreArchivo = gestorDeEvaluaciones.construirNombreArchivoExcel(
                request != null ? request.getNombreFuncion() : null);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(EXCEL_XLS);
        headers.setContentDisposition(
                ContentDisposition.attachment().filename(nombreArchivo).build());

        return new ResponseEntity<>(contenido, headers, HttpStatus.OK);
    }
}
