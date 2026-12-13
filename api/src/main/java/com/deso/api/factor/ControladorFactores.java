package com.deso.api.factor;

import com.deso.api.factor.dto.FactorDTO;
import com.deso.api.factor.dto.FactorRequestDTO;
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
 * Controlador REST para consulta y alta de Factores asociados a Competencias (CU16 y CU17).
 */
@RestController
@RequestMapping("/api/factores")
@Tag(name = "Factores (CU16 / CU17)", description = "Búsqueda de factores activos por competencia/nombre y alta de nuevos factores")
public class ControladorFactores {

    private final GestorDeFactores gestorDeFactores;

    public ControladorFactores(GestorDeFactores gestorDeFactores) {
        this.gestorDeFactores = gestorDeFactores;
    }

    @GetMapping
    @Operation(summary = "CU16 - Listar factores activos filtrando opcionalmente por nombre y código de competencia")
    public ResponseEntity<List<FactorDTO>> listarFactores(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer codigoCompetencia) {
        return ResponseEntity.ok(gestorDeFactores.buscarFactores(nombre, codigoCompetencia));
    }

    @GetMapping("/competencia/{codigoCompetencia}")
    @Operation(summary = "Listar los factores activos pertenecientes a una competencia")
    public ResponseEntity<List<FactorDTO>> listarPorCompetencia(
            @PathVariable Integer codigoCompetencia) {
        return ResponseEntity.ok(
                gestorDeFactores.buscarFactoresPorCompetencia(codigoCompetencia));
    }

    @PostMapping
    @Operation(summary = "CU17 - Dar de alta un nuevo factor con auditoría")
    public ResponseEntity<FactorDTO> darDeAlta(
            @Valid @RequestBody FactorRequestDTO solicitud) {
        FactorDTO creado = gestorDeFactores.darDeAltaFactor(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}