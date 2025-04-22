package com.abm.pubserver.exception;

public class PubServerBootstrapException extends RuntimeException{

    public PubServerBootstrapException(String errorMessage, Throwable cause){
        super(errorMessage, cause);
    }
}
