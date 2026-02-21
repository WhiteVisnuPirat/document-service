package com.itq.exception;

public class RegistrySaveException extends RuntimeException {
    public RegistrySaveException(Long documentId, String reason) {
        super(String.format("Failed to save registry entry for document %d: %s", documentId, reason));
    }
}
