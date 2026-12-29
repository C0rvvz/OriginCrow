package com.origincrow.salesservice.exception;

/**
 * Otro servicio no respondió (caído, red cortada o error 5xx).
 * Es distinto de un rechazo de negocio: la operación puede reintentarse más tarde.
 */
public class ServiceUnavailableException extends BusinessException {

    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
