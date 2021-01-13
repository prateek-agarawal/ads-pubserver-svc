package com.abm.beacon.net;

public interface Latch {
    boolean acquire();

    void release();
}
