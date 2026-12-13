package com.deso.api.competencia;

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
@RequestMapping("/api/competencias")
public class ControladorCompetencias {

    private final GestorDeCompetencias gestorDeCompetencias;

    public ControladorCompetencias(GestorDeCompetencias gestorDeCompetencias) {
        this.gestorDeCompetencias = gestorDeCompetencias;
    }

    @GetMapping
    public ResponseEntity<List<CompetenciaDTO>> listarCompetencias(
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestorDeCompetencias.buscarCompetencias(nombre));
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<CompetenciaDTO> buscarPorCodigo(@PathVariable Integer codigo) {
        return ResponseEntity.ok(gestorDeCompetencias.buscarCompetenciaPorCodigo(codigo));
    }

    @PostMapping
    public ResponseEntity<CompetenciaDTO> darDeAlta(
            @Valid @RequestBody CompetenciaRequestDTO solicitud) {
        CompetenciaDTO creada = gestorDeCompetencias.darDeAltaCompetencia(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}