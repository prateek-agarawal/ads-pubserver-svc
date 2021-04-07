package com.abm.pubserver.exception;

import com.abm.pubserver.constants.LogMessages;

public class ValidationException extends RuntimeException {
    private String code;

    public ValidationException(LogMessages logMessage) {
        this(logMessage.getId(), logMessage.getMessage());
    }

    public ValidationException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}