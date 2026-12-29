package com.origincrow.salesservice.seguridad;

/** No se pudo confirmar que quien hace el pedido o el pago es una persona. */
public class CaptchaException extends RuntimeException {
    public CaptchaException(String message) {
        super(message);
    }

    public CaptchaException(String message, Throwable cause) {
        super(message, cause);
    }
}
