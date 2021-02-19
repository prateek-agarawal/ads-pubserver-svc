package com.abm.pubserver.bridgesvc;

import com.abm.pubserver.config.TrackingConfig;
import com.abm.pubserver.meters.AdsBeaconMeterApi;
import com.google.inject.Inject;
import com.king.metrics.metering.Value;

import java.util.List;
import java.util.concurrent.LinkedBlockingDeque;

public class BridgeServiceQueue {
    private final LinkedBlockingDeque<BridgeServiceRequest> eventQueue;
    private final int QUEUE_SIZE;
    private final int BATCH_SIZE;
    private final int RESERVED_SPACE;
    private final Value currentEventQueueSize;

    @Inject
    public BridgeServiceQueue(TrackingConfig config, AdsBeaconMeterApi meterApi) {
        this.QUEUE_SIZE = config.getEventQueueSize();
        this.BATCH_SIZE = config.getBatchSize();
        this.RESERVED_SPACE = config.getReservedSpace();
        this.eventQueue = new LinkedBlockingDeque<>(QUEUE_SIZE);
        this.currentEventQueueSize = meterApi.eventQueueValue();
    }

    public boolean isEmpty() {
        return this.eventQueue.isEmpty();
    }

    public boolean put(BridgeServiceRequest queueItem) {
        boolean isQueued;
        if (queueItem.getCounter() != 0) {
            isQueued = this.eventQueue.offerFirst(queueItem);
        } else if (this.eventQueue.size() < QUEUE_SIZE - RESERVED_SPACE) {
            isQueued = this.eventQueue.offerLast(queueItem);
        } else
            isQueued = false;
        if (isQueued)
            currentEventQueueSize.set(this.eventQueue.size());
        return isQueued;
    }

    public BridgeServiceRequest poll() {
        BridgeServiceRequest request = this.eventQueue.poll();
        if (request != null) {
            currentEventQueueSize.set(this.eventQueue.size());
        }
        return request;
    }

    public void pollMultiple(List<BridgeServiceRequest> requestList) {
        this.eventQueue.drainTo(requestList, BATCH_SIZE);
        if (!requestList.isEmpty()) {
            currentEventQueueSize.set(this.eventQueue.size());
        }
    }

    public int getSize(){
        return this.eventQueue.size();
    }
}