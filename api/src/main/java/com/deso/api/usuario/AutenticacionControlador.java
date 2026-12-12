package com.deso.api.usuario;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AutenticacionControlador {

    private final GestorAutenticacion gestorAutenticacion;

    @PostMapping("/consultor")
    public ResponseEntity<RespuestaAutenticacionDTO> autenticarConsultor(
            @Valid @RequestBody SolicitudIngresoConsultorDTO solicitud) {
        return ResponseEntity.ok(gestorAutenticacion.autenticarConsultor(solicitud));
    }

    @PostMapping("/candidato")
    public ResponseEntity<RespuestaAutenticacionDTO> autenticarCandidato(
            @Valid @RequestBody SolicitudIngresoCandidatoDTO solicitud) {
        return ResponseEntity.ok(gestorAutenticacion.autenticarCandidato(solicitud));
    }

    @GetMapping("/usuarios/{idUsuario}")
    public ResponseEntity<RespuestaAutenticacionDTO> obtenerUsuario(@PathVariable Integer idUsuario) {
        return ResponseEntity.ok(gestorAutenticacion.obtenerUsuarioPorId(idUsuario));
    }
}