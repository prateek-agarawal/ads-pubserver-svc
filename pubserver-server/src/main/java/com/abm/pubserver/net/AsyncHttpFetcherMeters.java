package com.abm.pubserver.net;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterApiResolver;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

public class AsyncHttpFetcherMeters {
    private final Counter meterSuccess;
    private final Value meterActive;
    private final Sampler meterTime1;
    private final Value meterTime2;
    private final Value pendingQueueSize;
    private final Counter meterTotal;
    private final String name;
    private final Meters meters;

    public AsyncHttpFetcherMeters(MeterApiResolver meterApiResolver, String name) {
        this.meters = meterApiResolver.meterApi(Meters.class);
        this.meterSuccess = this.meters.success(name);
        this.meterActive = this.meters.active(name);
        this.meterTime1 = this.meters.averageTime(name);
        this.meterTime2 = this.meters.timeAccumMs(name);
        this.pendingQueueSize = this.meters.pendingQueueSize(name);
        this.meterTotal = this.meters.totalCount(name);
        this.name = name;
    }

    public void addedToQueue() {
        this.pendingQueueSize.incr();
    }

    public void removedFromQueue() {
        this.pendingQueueSize.decr();
    }

    public void incFailed(FailedReason failedReason) {
        this.meters.fail(this.name, failedReason).incr();
        this.meterTotal.incr();
    }

    public void incActive() {
        this.meterActive.incr();
    }

    public void decActive() {
        this.meterActive.decr();
    }

    // TODO: verify correctness
    public void measureResponseTime(long time) {
        this.meterTime1.sample(time);//.accumulateSmoothed(time, 0.001D);
        this.meterTime2.incr(time);//.addToValue(time);
    }

    public void incSuccess() {
        this.meterSuccess.incr();
        this.meterTotal.incr();
    }

    @MeterPath("net.async")
    public interface Meters {
        Value pendingQueueSize(@Name("name") String name);

        Counter success(@Name("name") String name);

        Counter fail(@Name("name") String name, @Name("reason") FailedReason failedReason);

        Value active(@Name("name") String name);

        Sampler averageTime(@Name("name") String name);

        Value timeAccumMs(@Name("name") String name);

        Counter totalCount(@Name("name") String name);
    }

    public enum FailedReason {
        MAX_PENDING,
        MAX_PARALLEL,
        HTTP_EXCEPTION;

        FailedReason() {
        }
    }
}

