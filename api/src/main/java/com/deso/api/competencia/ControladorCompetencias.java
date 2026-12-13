package com.deso.api.competencia;

import com.deso.api.competencia.dto.CompetenciaDTO;
import com.deso.api.competencia.dto.CompetenciaRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST para consulta y alta de Competencias (CU12 y CU13).
 */
@RestController
@RequestMapping("/api/competencias")
@Tag(name = "Competencias (CU12 / CU13)", description = "Búsqueda de competencias activas y alta de nuevas competencias")
public class ControladorCompetencias {

    private final GestorDeCompetencias gestorDeCompetencias;

    public ControladorCompetencias(GestorDeCompetencias gestorDeCompetencias) {
        this.gestorDeCompetencias = gestorDeCompetencias;
    }

    @GetMapping
    @Operation(summary = "CU12 - Listar competencias activas filtrando opcionalmente por nombre (contiene)")
    public ResponseEntity<List<CompetenciaDTO>> listarCompetencias(
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestorDeCompetencias.buscarCompetencias(nombre));
    }

    @GetMapping("/{codigo}")
    @Operation(summary = "Obtener una competencia activa por su código único")
    public ResponseEntity<CompetenciaDTO> buscarPorCodigo(@PathVariable Integer codigo) {
        return ResponseEntity.ok(gestorDeCompetencias.buscarCompetenciaPorCodigo(codigo));
    }

    @PostMapping
    @Operation(summary = "CU13 - Dar de alta una nueva competencia con auditoría")
    public ResponseEntity<CompetenciaDTO> darDeAlta(
            @Valid @RequestBody CompetenciaRequestDTO solicitud) {
        CompetenciaDTO creada = gestorDeCompetencias.darDeAltaCompetencia(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}