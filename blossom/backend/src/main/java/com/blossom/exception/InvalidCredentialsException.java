package com.blossom.exception;

/**
 * Email desconocido o contrasena incorrecta. Se traduce a 401 con un mensaje
 * deliberadamente generico: distinguir ambos casos permitiria averiguar que
 * emails estan registrados.
 */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException() {
        super("Credenciales invalidas");
    }
}
