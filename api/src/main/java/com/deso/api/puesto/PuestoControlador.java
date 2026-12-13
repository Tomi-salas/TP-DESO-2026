package com.deso.api.puesto;

import com.deso.api.puesto.dto.PuestoDTO;
import com.deso.api.puesto.dto.SolicitudAltaPuestoDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

/**
 * Controlador REST del CU09 para el alta y consulta de puestos o funciones.
 */
@RestController
@RequestMapping("/api/puestos")
@RequiredArgsConstructor
@Tag(name = "Puestos (CU09)", description = "Alta de puestos con competencias requeridas y consulta de puestos activos")
public class PuestoControlador {

    private final GestorPuestos gestorPuestos;

    @Operation(
            summary = "Dar de alta un puesto",
            description = "Crea un puesto activo validando unicidad de código, unicidad de nombre por empresa, competencias activas y puntajes mínimos de 0 a 10.")
    @PostMapping
    public ResponseEntity<PuestoDTO> crearPuesto(@Valid @RequestBody SolicitudAltaPuestoDTO solicitud) {
        PuestoDTO creado = gestorPuestos.darDeAltaPuesto(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(
            summary = "Buscar puestos activos",
            description = "Filtra puestos activos por código, nombre y empresa.")
    @GetMapping
    public List<PuestoDTO> buscarPuestos(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return gestorPuestos.buscarPuestos(codigo, nombre, empresa);
    }

    @Operation(
            summary = "Listar empresas activas",
            description = "Retorna el listado de empresas con puestos activos registrados.")
    @GetMapping("/empresas")
    public List<String> listarEmpresasActivas() {
        return gestorPuestos.listarEmpresasActivas();
    }

    @Operation(
            summary = "Buscar puesto por código",
            description = "Obtiene el detalle de un puesto activo a partir de su código único.")
    @GetMapping("/{codigo}")
    public ResponseEntity<PuestoDTO> buscarPorCodigo(@PathVariable Integer codigo) {
        return ResponseEntity.ok(gestorPuestos.buscarPorCodigo(codigo));
    }
}