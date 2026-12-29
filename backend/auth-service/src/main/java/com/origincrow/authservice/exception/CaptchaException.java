package com.origincrow.authservice.exception;

/** No se pudo confirmar que quien envía el formulario es una persona. */
public class CaptchaException extends RuntimeException {
    public CaptchaException(String message) {
        super(message);
    }

    public CaptchaException(String message, Throwable cause) {
        super(message, cause);
    }
}
