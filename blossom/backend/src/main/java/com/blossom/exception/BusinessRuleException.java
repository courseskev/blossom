package com.blossom.exception;

/**
 * Una regla de negocio impide la operacion (stock insuficiente, email ya
 * registrado). Se traduce a 409: la peticion es valida, el estado actual no
 * permite atenderla.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
