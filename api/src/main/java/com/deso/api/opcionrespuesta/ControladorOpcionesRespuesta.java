package com.deso.api.opcionrespuesta;

import jakarta.validation.Valid;
import java.util.List;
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

@RestController
@RequestMapping("/api/opciones-respuesta")
public class ControladorOpcionesRespuesta {

    private final GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;

    public ControladorOpcionesRespuesta(GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas) {
        this.gestorOpcionesDeRespuestas = gestorOpcionesDeRespuestas;
    }

    @GetMapping
    public ResponseEntity<List<OpcionRespuestaDTO>> listarOpciones(
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.buscarOpciones(nombre));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OpcionRespuestaDTO> buscarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.buscarOpcionPorId(id));
    }

    @PostMapping
    public ResponseEntity<OpcionRespuestaDTO> darDeAlta(
            @Valid @RequestBody OpcionRespuestaRequestDTO solicitud) {
        OpcionRespuestaDTO creada = gestorOpcionesDeRespuestas.darDeAltaOpcion(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<OpcionRespuestaDTO> modificar(
            @PathVariable Integer id,
            @Valid @RequestBody OpcionRespuestaRequestDTO solicitud) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.modificarOpcion(id, solicitud));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> darDeBaja(@PathVariable Integer id) {
        gestorOpcionesDeRespuestas.darDeBajaOpcion(id);
        return ResponseEntity.noContent().build();
    }
}