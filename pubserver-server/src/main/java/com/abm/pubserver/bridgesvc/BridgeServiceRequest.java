package com.abm.pubserver.bridgesvc;

import com.fasterxml.jackson.annotation.JsonIgnore;

public abstract class BridgeServiceRequest {
    @JsonIgnore
    private int counter;

    @JsonIgnore
    public String customerEnv;

    public BridgeServiceRequest() {
        this.counter = 0;
    }

    public abstract String toString();

    public void incrCounter() {
        this.counter++;
    }

    public int getCounter() {
        return this.counter;
    }
}
