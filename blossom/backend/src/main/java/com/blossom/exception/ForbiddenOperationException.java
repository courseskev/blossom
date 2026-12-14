package com.blossom.exception;

/** El usuario esta autenticado pero no puede operar sobre este recurso. Se traduce a 403. */
public class ForbiddenOperationException extends RuntimeException {

    public ForbiddenOperationException(String message) {
        super(message);
    }
}
