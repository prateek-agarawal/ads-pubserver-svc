package com.abm.pubserver.net;

import java.util.concurrent.atomic.AtomicInteger;

public class EvictingLatch implements Latch {
    private final Object QUEUE_LOCK = new Object();
    private final AtomicInteger queueLatch = new AtomicInteger();
    private final int maxQueueSize;

    public EvictingLatch(int maxQueueSize) {
        this.maxQueueSize = maxQueueSize;
    }

    private boolean increaseItemsInQueue() {
        synchronized(this.QUEUE_LOCK) {
            if (this.queueLatch.get() >= this.maxQueueSize) {
                return false;
            } else {
                this.queueLatch.incrementAndGet();
                return true;
            }
        }
    }

    public boolean acquire() {
        return this.increaseItemsInQueue();
    }

    public void release() {
        this.queueLatch.decrementAndGet();
    }
}
