package com.abm.pubserver.net;

import java.util.concurrent.Semaphore;

public class BlockingLatch implements Latch {
    private final Semaphore queueLatch;

    public BlockingLatch(int maxQueueSize) {
        this.queueLatch = new Semaphore(maxQueueSize);
    }

    public boolean acquire() {
        try {
            this.queueLatch.acquire();
            return true;
        } catch (InterruptedException var2) {
            return false;
        }
    }

    public void release() {
        this.queueLatch.release();
    }
}
