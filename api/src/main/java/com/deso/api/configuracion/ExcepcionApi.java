package com.deso.api.configuracion;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ExcepcionApi extends RuntimeException {

    private final HttpStatus estado;

    public ExcepcionApi(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }
}