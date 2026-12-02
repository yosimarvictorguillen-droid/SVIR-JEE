package com.svir.jee.api;

/** Cuerpo JSON de los errores de la API: {"error": "mensaje"}. */
public class ErrorDTO {

    private final String error;

    public ErrorDTO(String error) {
        this.error = error;
    }

    public String getError() {
        return error;
    }
}
