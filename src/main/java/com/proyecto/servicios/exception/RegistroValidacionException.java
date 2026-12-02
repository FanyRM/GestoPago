package com.proyecto.servicios.exception;

import java.util.Map;

public class RegistroValidacionException extends RuntimeException {

    private final Map<String, String> errores;

    public RegistroValidacionException(String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.errores = Map.copyOf(errores);
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
