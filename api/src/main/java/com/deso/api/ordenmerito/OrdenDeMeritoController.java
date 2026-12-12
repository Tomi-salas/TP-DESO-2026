package com.deso.api.ordenmerito;

import com.deso.api.ordenmerito.dto.EvaluacionDTO;
import com.deso.api.ordenmerito.dto.GenerarOrdenMeritoRequestDTO;
import com.deso.api.ordenmerito.dto.OrdenDeMeritoDTO;
import com.deso.api.ordenmerito.dto.PuestoOrdenMeritoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
 * Controlador REST del CU28 — Emitir Orden de Mérito.
 */
@RestController
@RequestMapping("/api/orden-merito")
@Tag(name = "Orden de Mérito (CU28)", description = "Búsqueda de puestos evaluados, selección de evaluaciones, emisión de ranking 0..100 e impresión")
public class OrdenDeMeritoController {

    private static final MediaType HTML_UTF8 =
            new MediaType("text", "html", StandardCharsets.UTF_8);

    private final GestorDeOrdenDeMerito gestorDeOrdenDeMerito;

    public OrdenDeMeritoController(GestorDeOrdenDeMerito gestorDeOrdenDeMerito) {
        this.gestorDeOrdenDeMerito = gestorDeOrdenDeMerito;
    }

    @GetMapping("/puestos")
    @Operation(summary = "Listar puestos activos con cantidad de candidatos y evaluaciones completas (Decisión #2)")
    public ResponseEntity<List<PuestoOrdenMeritoDTO>> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return ResponseEntity.ok(
                gestorDeOrdenDeMerito.buscarPuestosParaOrdenMerito(codigo, nombre, empresa));
    }

    @GetMapping("/puestos/{codigoPuesto}/evaluaciones")
    @Operation(summary = "Obtener las evaluaciones disponibles de un puesto para seleccionar en el Orden de Mérito")
    public ResponseEntity<List<EvaluacionDTO>> seleccionarEvaluaciones(
            @PathVariable Integer codigoPuesto) {
        return ResponseEntity.ok(
                gestorDeOrdenDeMerito.seleccionarEvaluaciones(codigoPuesto));
    }

    @PostMapping("/puestos/{codigoPuesto}/generar")
    @Operation(summary = "Generar el Orden de Mérito (Aprobados, No Aprobados y Resto) para las evaluaciones seleccionadas")
    public ResponseEntity<OrdenDeMeritoDTO> generarOrdenDeMerito(
            @PathVariable Integer codigoPuesto,
            @RequestBody GenerarOrdenMeritoRequestDTO request) {
        return ResponseEntity.ok(
                gestorDeOrdenDeMerito.generarOrdenDeMerito(
                        codigoPuesto,
                        request != null ? request.getIdsEvaluaciones() : List.of(),
                        request != null ? request.getIdUsuario() : null));
    }

    @PostMapping("/imprimir")
    @Operation(summary = "Generar documento HTML imprimible del Orden de Mérito")
    public ResponseEntity<String> imprimirOrdenDeMerito(
            @RequestBody OrdenDeMeritoDTO orden) {
        String html = gestorDeOrdenDeMerito.imprimirOrdenDeMerito(orden);
        return ResponseEntity.ok().contentType(HTML_UTF8).body(html);
    }
}
