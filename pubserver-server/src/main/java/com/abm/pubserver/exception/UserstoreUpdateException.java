package com.abm.pubserver.exception;

public class UserstoreUpdateException extends RuntimeException {

    public UserstoreUpdateException(String errorMessage){
        super(errorMessage);
    }
    public UserstoreUpdateException(String errorMessage, Throwable cause) {
        super(errorMessage, cause);
    }
}
