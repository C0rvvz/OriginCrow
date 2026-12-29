package com.origincrow.authservice.exception;

/** Otro microservicio no respondió y la operación no puede quedar a medias (503). */
public class ServicioNoDisponibleException extends RuntimeException {

    public ServicioNoDisponibleException(String message) {
        super(message);
    }

    public ServicioNoDisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
