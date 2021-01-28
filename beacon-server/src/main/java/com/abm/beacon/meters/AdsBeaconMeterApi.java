package com.abm.beacon.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

@MeterPath("service")
public interface AdsBeaconMeterApi {

    Counter invalidBeaconPixelEventsCount();

    Counter beaconPixelEventsCount();

    /**
     *
     * Meters for Bridge Service call.
     * Calculate total, failed, and successful calls counts respectively.
     */
    Counter bridgeSvcCallCount();
    Counter bridgeSvcCallFailedCount();
    Counter bridgeSvcSuccessCount();

    Counter bridgeSvcRequestCount();
    Counter bridgeSvcFailedResponseCount();
    Counter bridgeSvcSuccessResponseCount();

    /**
     * Calculates the number of items in the Tracking Queue.
     */
    Value eventQueueValue();

}
