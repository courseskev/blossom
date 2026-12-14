package com.blossom.exception;

/** El recurso pedido no existe. Se traduce a 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public static ResourceNotFoundException of(String resource, Object id) {
        return new ResourceNotFoundException("%s no encontrado: %s".formatted(resource, id));
    }
}
