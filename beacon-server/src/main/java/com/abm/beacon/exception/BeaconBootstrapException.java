package com.abm.beacon.exception;

public class BeaconBootstrapException extends RuntimeException{

    public BeaconBootstrapException(String errorMessage, Throwable cause){
        super(errorMessage, cause);
    }
}
