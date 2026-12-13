package com.deso.api.opcionrespuesta;

import com.deso.api.opcionrespuesta.dto.OpcionRespuestaDTO;
import com.deso.api.opcionrespuesta.dto.OpcionRespuestaRequestDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/**
 * Controlador REST para gestión de Opciones de Respuesta e ítems ordenados (CU24, CU29, CU30 y CU31).
 */
@RestController
@RequestMapping("/api/opciones-respuesta")
@Tag(name = "Opciones de Respuesta (CU24 / CU29-31)", description = "Búsqueda, alta, modificación y baja lógica de escalas de opciones de respuesta")
public class ControladorOpcionesRespuesta {

    private final GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas;

    public ControladorOpcionesRespuesta(GestorOpcionesDeRespuestas gestorOpcionesDeRespuestas) {
        this.gestorOpcionesDeRespuestas = gestorOpcionesDeRespuestas;
    }

    @GetMapping
    @Operation(summary = "CU24 - Listar opciones de respuesta activas filtrando opcionalmente por nombre")
    public ResponseEntity<List<OpcionRespuestaDTO>> listarOpciones(
            @RequestParam(required = false) String nombre) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.buscarOpciones(nombre));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener una opción de respuesta activa y sus ítems ordenados por ID")
    public ResponseEntity<OpcionRespuestaDTO> buscarPorId(@PathVariable Integer id) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.buscarOpcionPorId(id));
    }

    @PostMapping
    @Operation(summary = "CU29 - Dar de alta una nueva opción de respuesta con al menos 2 ítems consecutivos")
    public ResponseEntity<OpcionRespuestaDTO> darDeAlta(
            @Valid @RequestBody OpcionRespuestaRequestDTO solicitud) {
        OpcionRespuestaDTO creada = gestorOpcionesDeRespuestas.darDeAltaOpcion(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    @Operation(summary = "CU30 - Modificar descripción e ítems de una opción de respuesta")
    public ResponseEntity<OpcionRespuestaDTO> modificar(
            @PathVariable Integer id,
            @Valid @RequestBody OpcionRespuestaRequestDTO solicitud) {
        return ResponseEntity.ok(gestorOpcionesDeRespuestas.modificarOpcion(id, solicitud));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "CU31 - Dar de baja lógica una opción de respuesta si no la usan preguntas activas")
    public ResponseEntity<Void> darDeBaja(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer idUsuario) {
        gestorOpcionesDeRespuestas.darDeBajaOpcion(id, idUsuario);
        return ResponseEntity.noContent().build();
    }
}