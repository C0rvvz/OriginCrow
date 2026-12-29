package com.origincrow.authservice.exception;

/** La contraseña es correcta pero la cuenta aún no confirma su correo. */
public class CorreoNoVerificadoException extends RuntimeException {

    private final String correo;

    public CorreoNoVerificadoException(String correo) {
        super("Antes de entrar, confirma tu correo con el enlace que te enviamos.");
        this.correo = correo;
    }

    public String getCorreo() {
        return correo;
    }
}
