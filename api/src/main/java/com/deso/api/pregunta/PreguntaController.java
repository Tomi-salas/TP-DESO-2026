package com.deso.api.pregunta;

import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.factor.dto.FactorDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaDTO;
import com.deso.api.pregunta.dto.OperacionPreguntaResponseDTO;
import com.deso.api.pregunta.dto.PreguntaDTO;
import com.deso.api.pregunta.dto.PreguntaRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST de Gestión de Preguntas (CU20, CU21, CU22 y CU23).
 */
@RestController
@RequestMapping("/api/preguntas")
@Tag(name = "Preguntas (CU20 - CU23)", description = "Búsqueda, alta, modificación y baja lógica de preguntas")
public class PreguntaController {

    private final GestorDePreguntas gestorDePreguntas;

    public PreguntaController(GestorDePreguntas gestorDePreguntas) {
        this.gestorDePreguntas = gestorDePreguntas;
    }

    @GetMapping("/catalogos/competencias")
    @Operation(summary = "Listar competencias activas para filtros y formulario de preguntas")
    public ResponseEntity<List<CompetenciaDTO>> obtenerCompetencias() {
        return ResponseEntity.ok(gestorDePreguntas.obtenerCompetencias());
    }

    @GetMapping("/catalogos/competencias/{codigoCompetencia}/factores")
    @Operation(summary = "Listar factores activos de una competencia seleccionada")
    public ResponseEntity<List<FactorDTO>> obtenerFactores(
            @PathVariable Integer codigoCompetencia) {
        return ResponseEntity.ok(gestorDePreguntas.obtenerFactoresPorCompetencia(codigoCompetencia));
    }

    @GetMapping("/catalogos/opciones-respuesta")
    @Operation(summary = "Listar opciones de respuesta activas con sus ítems ordenados")
    public ResponseEntity<List<OpcionRespuestaDTO>> obtenerOpcionesDeRespuesta() {
        return ResponseEntity.ok(gestorDePreguntas.obtenerOpcionesDeRespuesta());
    }

    @GetMapping
    @Operation(summary = "CU20 - Buscar preguntas activas (exige al menos un criterio)")
    public ResponseEntity<List<PreguntaDTO>> buscarPreguntas(
            @RequestParam(required = false) Integer codigoCompetencia,
            @RequestParam(required = false) Integer codigoFactor,
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(
                gestorDePreguntas.buscarPreguntas(codigoCompetencia, codigoFactor, nombre));
    }

    @GetMapping("/{idPregunta}")
    @Operation(summary = "Obtener una pregunta activa por su ID")
    public ResponseEntity<PreguntaDTO> obtenerPorId(@PathVariable Integer idPregunta) {
        return ResponseEntity.ok(gestorDePreguntas.obtenerPreguntaPorId(idPregunta));
    }

    @PostMapping
    @Operation(summary = "CU21 - Dar de alta una nueva pregunta")
    public ResponseEntity<OperacionPreguntaResponseDTO> altaPregunta(
            @Valid @RequestBody PreguntaRequestDTO request) {
        OperacionPreguntaResponseDTO resp = gestorDePreguntas.altaPregunta(request);
        HttpStatus status = resp.getResultado() == ResultadoAltaPregunta.OK
                ? HttpStatus.CREATED
                : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(resp);
    }

    @PutMapping("/{idPregunta}")
    @Operation(summary = "CU22 - Modificar una pregunta preservando opciones históricas")
    public ResponseEntity<OperacionPreguntaResponseDTO> modificarPregunta(
            @PathVariable Integer idPregunta,
            @Valid @RequestBody PreguntaRequestDTO request) {
        OperacionPreguntaResponseDTO resp =
                gestorDePreguntas.modificarPregunta(idPregunta, request);
        HttpStatus status = resp.getResultado() == ResultadoAltaPregunta.OK
                ? HttpStatus.OK
                : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(resp);
    }

    @DeleteMapping("/{idPregunta}")
    @Operation(summary = "CU23 - Dar de baja lógica una pregunta con auditoría")
    public ResponseEntity<Map<String, String>> bajaPregunta(
            @PathVariable Integer idPregunta,
            @RequestParam(required = false) Integer idUsuario) {
        String mensaje = gestorDePreguntas.bajaPregunta(idPregunta, idUsuario);
        return ResponseEntity.ok(Map.of("mensaje", mensaje));
    }
}