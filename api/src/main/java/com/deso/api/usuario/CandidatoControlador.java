package com.deso.api.usuario;

import com.deso.api.usuario.dto.CandidatoDTO;
import com.deso.api.usuario.dto.ResultadoImportacionCandidatosDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controlador REST del CU06 para importación masiva desde CSV y consulta de candidatos.
 */
@RestController
@RequestMapping("/api/candidatos")
@RequiredArgsConstructor
@Tag(name = "Candidatos (CU06)", description = "Importación masiva por CSV y consulta de la nómina de candidatos")
public class CandidatoControlador {

    private final GestorCandidatos gestorCandidatos;

    @Operation(
            summary = "Importar candidatos desde CSV",
            description = "Procesa un archivo CSV de 11 columnas separadas por ';', aplicando altas, modificaciones, bajas lógicas y auditoría.")
    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoImportacionCandidatosDTO> importarCandidatos(
            @RequestParam("archivo") MultipartFile archivo,
            @RequestParam(value = "idUsuario", required = false) Integer idUsuario) {
        return ResponseEntity.ok(gestorCandidatos.importarDesdeCsv(archivo, idUsuario));
    }

    @Operation(
            summary = "Buscar candidatos",
            description = "Lista candidatos filtrando opcionalmente por nombre, apellido y número de candidato.")
    @GetMapping
    public List<CandidatoDTO> buscarCandidatos(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nroCandidato) {
        return gestorCandidatos.buscarCandidatos(nombre, apellido, nroCandidato);
    }
}