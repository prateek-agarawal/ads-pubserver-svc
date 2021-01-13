package com.abm.beacon.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

@MeterPath("cache")
public interface CacheMeterApi {
    Counter lruReadCount(@Name("cacheName") String cacheName);

    Counter lruReadMissCount(@Name("cacheName") String cacheName);

    Counter lruWriteCount(@Name("cacheName") String cacheName);

    Counter lruManualEvictCount(@Name("cacheName") String cacheName);

    Value lruKeyCount(@Name("cacheName") String cacheName);
}
