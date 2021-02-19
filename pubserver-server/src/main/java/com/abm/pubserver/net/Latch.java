package com.abm.pubserver.net;

public interface Latch {
    boolean acquire();

    void release();
}
