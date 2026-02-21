package com.itq.exception;

import com.itq.model.entity.DocumentStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(DocumentStatus current, DocumentStatus target) {
        super(String.format("Invalid status transition from %s to %s", current, target));
    }

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
