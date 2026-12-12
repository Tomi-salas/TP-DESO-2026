package com.deso.api.cuestionario;

import com.deso.api.cuestionario.dto.AccesoCandidatoCuestionarioRequestDTO;
import com.deso.api.cuestionario.dto.BloqueCuestionarioDTO;
import com.deso.api.cuestionario.dto.CuestionarioDTO;
import com.deso.api.cuestionario.dto.GuardarBloqueRequestDTO;
import com.deso.api.cuestionario.dto.ResultadoFinalizacionDTO;
import com.deso.api.cuestionario.dto.ResultadoGuardadoBloqueDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST del CU26 — Completar Cuestionario y CU32 — Finalizar Cuestionarios Vencidos.
 */
@RestController
@RequestMapping("/api/cuestionarios")
@Tag(name = "Cuestionarios (CU26 / CU32)", description = "Acceso al cuestionario, resolución por bloques sin retroceso, cálculo de puntajes y cierre de vencidos")
public class CuestionarioController {

    private final GestorDeCuestionario gestorDeCuestionario;
    private final GestorDeFinalizacionCuestionarios gestorDeFinalizacion;

    public CuestionarioController(
            GestorDeCuestionario gestorDeCuestionario,
            GestorDeFinalizacionCuestionarios gestorDeFinalizacion) {
        this.gestorDeCuestionario = gestorDeCuestionario;
        this.gestorDeFinalizacion = gestorDeFinalizacion;
    }

    @PostMapping("/acceso")
    @Operation(summary = "Validar credenciales del candidato y obtener instrucciones del cuestionario activo")
    public ResponseEntity<CuestionarioDTO> accederConCredenciales(
            @Valid @RequestBody AccesoCandidatoCuestionarioRequestDTO request) {
        return ResponseEntity.ok(gestorDeCuestionario.accederConCredenciales(request));
    }

    @GetMapping("/activo/{legajo}")
    @Operation(summary = "Obtener cuestionario activo/en proceso e instrucciones a partir del legajo del candidato")
    public ResponseEntity<CuestionarioDTO> obtenerCuestionarioActivo(
            @PathVariable Integer legajo) {
        return ResponseEntity.ok(gestorDeCuestionario.obtenerCuestionarioActivo(legajo));
    }

    @PostMapping("/{idCuestionario}/iniciar")
    @Operation(summary = "Iniciar o retomar cuestionario y recuperar el primer bloque pendiente de responder")
    public ResponseEntity<BloqueCuestionarioDTO> iniciarCuestionario(
            @PathVariable Integer idCuestionario) {
        return ResponseEntity.ok(gestorDeCuestionario.iniciarCuestionario(idCuestionario));
    }

    @PostMapping("/{idCuestionario}/bloques/{nroBloque}/respuestas")
    @Operation(summary = "Guardar las respuestas de un bloque y avanzar al siguiente (o finalizar si era el último)")
    public ResponseEntity<ResultadoGuardadoBloqueDTO> guardarRespuestasBloque(
            @PathVariable Integer idCuestionario,
            @PathVariable Integer nroBloque,
            @Valid @RequestBody GuardarBloqueRequestDTO request) {
        return ResponseEntity.ok(
                gestorDeCuestionario.guardarRespuestasBloque(
                        idCuestionario,
                        nroBloque,
                        request != null ? request.getRespuestas() : List.of()));
    }

    @PostMapping("/{idCuestionario}/finalizar")
    @Operation(summary = "Forzar cierre o finalización del cuestionario (ej. al agotarse el reloj en pantalla)")
    public ResponseEntity<CuestionarioDTO> finalizarCuestionario(
            @PathVariable Integer idCuestionario) {
        return ResponseEntity.ok(gestorDeCuestionario.finalizarCuestionario(idCuestionario));
    }

    @PostMapping("/procesar-vencidos")
    @Operation(summary = "Ejecutar manualmente el proceso de cierre de cuestionarios vencidos (CU32)")
    public ResponseEntity<ResultadoFinalizacionDTO> finalizarVencidos() {
        return ResponseEntity.ok(gestorDeFinalizacion.finalizarCuestionariosVencidos());
    }
}
