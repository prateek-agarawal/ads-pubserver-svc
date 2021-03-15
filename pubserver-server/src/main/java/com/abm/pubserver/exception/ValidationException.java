package com.abm.pubserver.exception;

import com.abm.pubserver.constants.ResponseMessages;

public class ValidationException extends RuntimeException {
    private String code;

    public ValidationException(ResponseMessages responseMessage) {
        this(responseMessage.getId(), responseMessage.getMessage());
    }

    public ValidationException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}