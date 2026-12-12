package com.deso.api.puesto;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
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
@RequestMapping("/api/puestos")
@RequiredArgsConstructor
public class PuestoControlador {

    private final GestorPuestos gestorPuestos;

    @PostMapping
    public ResponseEntity<PuestoDTO> crearPuesto(@Valid @RequestBody SolicitudAltaPuestoDTO solicitud) {
        PuestoDTO creado = gestorPuestos.darDeAltaPuesto(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping
    public List<PuestoDTO> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return gestorPuestos.buscarPuestos(codigo, nombre, empresa);
    }

    @GetMapping("/empresas")
    public List<String> listarEmpresasActivas() {
        return gestorPuestos.listarEmpresasActivas();
    }

    @GetMapping("/{codigo}")
    public ResponseEntity<PuestoDTO> buscarPorCodigo(@PathVariable Integer codigo) {
        return ResponseEntity.ok(gestorPuestos.buscarPorCodigo(codigo));
    }
}