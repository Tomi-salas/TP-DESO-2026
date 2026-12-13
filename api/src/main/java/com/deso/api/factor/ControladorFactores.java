package com.deso.api.factor;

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

@RestController
@RequestMapping("/api/factores")
public class ControladorFactores {

    private final GestorDeFactores gestorDeFactores;

    public ControladorFactores(GestorDeFactores gestorDeFactores) {
        this.gestorDeFactores = gestorDeFactores;
    }

    @GetMapping
    public ResponseEntity<List<FactorDTO>> listarFactores(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer codigoCompetencia) {
        return ResponseEntity.ok(gestorDeFactores.buscarFactores(nombre, codigoCompetencia));
    }

    @GetMapping("/competencia/{codigoCompetencia}")
    public ResponseEntity<List<FactorDTO>> listarPorCompetencia(
            @PathVariable Integer codigoCompetencia) {
        return ResponseEntity.ok(
                gestorDeFactores.buscarFactoresPorCompetencia(codigoCompetencia));
    }

    @PostMapping
    public ResponseEntity<FactorDTO> darDeAlta(
            @Valid @RequestBody FactorRequestDTO solicitud) {
        FactorDTO creado = gestorDeFactores.darDeAltaFactor(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}