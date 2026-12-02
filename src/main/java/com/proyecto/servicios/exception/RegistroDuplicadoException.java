package com.proyecto.servicios.exception;

import java.util.Map;

public class RegistroDuplicadoException extends RuntimeException {

    private final Map<String, String> errores;

    public RegistroDuplicadoException(String mensaje, Map<String, String> errores) {
        super(mensaje);
        this.errores = Map.copyOf(errores);
    }

    public Map<String, String> getErrores() {
        return errores;
    }
}
