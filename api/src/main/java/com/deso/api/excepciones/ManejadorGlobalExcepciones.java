package com.deso.api.excepciones;

import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ManejadorGlobalExcepciones {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<RespuestaErrorApi> manejarNoEncontrado(
            RecursoNoEncontradoException ex, HttpServletRequest peticion) {
        return armarRespuesta(HttpStatus.NOT_FOUND, ex.getMessage(), peticion, null);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<RespuestaErrorApi> manejarReglaNegocio(
            ReglaNegocioException ex, HttpServletRequest peticion) {
        return armarRespuesta(HttpStatus.BAD_REQUEST, ex.getMessage(), peticion, null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaErrorApi> manejarErrorValidacion(
            MethodArgumentNotValidException ex, HttpServletRequest peticion) {
        Map<String, String> erroresCampos = new LinkedHashMap<>();
        for (FieldError errorCampo : ex.getBindingResult().getFieldErrors()) {
            erroresCampos.putIfAbsent(errorCampo.getField(), errorCampo.getDefaultMessage());
        }
        return armarRespuesta(
                HttpStatus.BAD_REQUEST,
                "Hay datos inválidos en la solicitud.",
                peticion,
                erroresCampos);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaErrorApi> manejarCuerpoInvalido(
            HttpMessageNotReadableException ex, HttpServletRequest peticion) {
        return armarRespuesta(
                HttpStatus.BAD_REQUEST,
                "El formato del cuerpo enviado o algún valor (como el tipo) no es válido.",
                peticion,
                null);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<RespuestaErrorApi> manejarTipoParametroInvalido(
            MethodArgumentTypeMismatchException ex, HttpServletRequest peticion) {
        return armarRespuesta(
                HttpStatus.BAD_REQUEST,
                "El parámetro '" + ex.getName() + "' tiene un formato inválido.",
                peticion,
                null);
    }

    private ResponseEntity<RespuestaErrorApi> armarRespuesta(
            HttpStatus estado,
            String mensaje,
            HttpServletRequest peticion,
            Map<String, String> erroresPorCampo) {
        RespuestaErrorApi cuerpo = RespuestaErrorApi.builder()
                .fechaHora(LocalDateTime.now())
                .estadoHttp(estado.value())
                .motivo(estado.getReasonPhrase())
                .mensaje(mensaje)
                .ruta(peticion.getRequestURI())
                .erroresPorCampo(erroresPorCampo)
                .build();
        return ResponseEntity.status(estado).body(cuerpo);
    }
}