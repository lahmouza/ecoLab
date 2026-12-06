package com.ecolab.exception;

/** Conflit avec l'état actuel (ex. nom déjà utilisé) → HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
