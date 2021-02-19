package com.abm.pubserver.exception;

public class BeaconBootstrapException extends RuntimeException{

    public BeaconBootstrapException(String errorMessage, Throwable cause){
        super(errorMessage, cause);
    }
}
