package com.deso.api.configuracion;

import com.deso.api.excepciones.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ManejadorGlobalExcepciones {

    @ExceptionHandler(ExcepcionApi.class)
    public ResponseEntity<ApiErrorResponse> manejarExcepcionApi(
            ExcepcionApi ex, HttpServletRequest request) {
        HttpStatus status = ex.getEstado();
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(ex.getMessage())
                .path(request != null ? request.getRequestURI() : null)
                .fieldErrors(null)
                .build();
        return ResponseEntity.status(status).body(body);
    }
}