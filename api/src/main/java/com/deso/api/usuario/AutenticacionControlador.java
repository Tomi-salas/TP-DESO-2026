package com.deso.api.usuario;

import com.deso.api.usuario.dto.RespuestaAutenticacionDTO;
import com.deso.api.usuario.dto.SolicitudIngresoCandidatoDTO;
import com.deso.api.usuario.dto.SolicitudIngresoConsultorDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST del CU01 para autenticación de Consultores y Candidatos.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Autenticación (CU01)", description = "Ingreso de Consultores (LDAP) y Candidatos al sistema")
public class AutenticacionControlador {

    private final GestorAutenticacion gestorAutenticacion;

    @Operation(
            summary = "Autenticar Consultor",
            description = "Valida las credenciales del consultor mediante LDAP y verifica su rol activo.")
    @PostMapping("/consultor")
    public ResponseEntity<RespuestaAutenticacionDTO> autenticarConsultor(
            @Valid @RequestBody SolicitudIngresoConsultorDTO solicitud) {
        return ResponseEntity.ok(gestorAutenticacion.autenticarConsultor(solicitud));
    }

    @Operation(
            summary = "Autenticar Candidato",
            description = "Valida documento, clave de acceso y límite de ingresos del cuestionario activo del candidato.")
    @PostMapping("/candidato")
    public ResponseEntity<RespuestaAutenticacionDTO> autenticarCandidato(
            @Valid @RequestBody SolicitudIngresoCandidatoDTO solicitud) {
        return ResponseEntity.ok(gestorAutenticacion.autenticarCandidato(solicitud));
    }

    @Operation(
            summary = "Obtener usuario por ID",
            description = "Retorna los datos de sesión y rol activo asociados al identificador de usuario.")
    @GetMapping("/usuarios/{idUsuario}")
    public ResponseEntity<RespuestaAutenticacionDTO> obtenerUsuario(@PathVariable Integer idUsuario) {
        return ResponseEntity.ok(gestorAutenticacion.obtenerUsuarioPorId(idUsuario));
    }
}