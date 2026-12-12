package com.deso.api.usuario;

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

@RestController
@RequestMapping("/api/candidatos")
@RequiredArgsConstructor
public class CandidatoControlador {

    private final GestorCandidatos gestorCandidatos;

    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoImportacionCandidatosDTO> importarCandidatos(
            @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.ok(gestorCandidatos.importarDesdeCsv(archivo));
    }

    @GetMapping
    public List<CandidatoDTO> buscarCandidatos(
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nroCandidato) {
        return gestorCandidatos.buscarCandidatos(nombre, apellido, nroCandidato);
    }
}