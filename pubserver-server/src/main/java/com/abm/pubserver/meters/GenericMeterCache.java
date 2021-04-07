package com.abm.pubserver.meters;

import com.king.metrics.metering.Meter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class GenericMeterCache<K, T extends Meter> {

    private final Map<K, T> meterCache;

    public GenericMeterCache() {
        this.meterCache = new ConcurrentHashMap<>();
    }

    public T getMeter(K key, Supplier<T> meterFn) {
        T meter = this.meterCache.get(key);
        if (null == meter) {
            meter = meterFn.get();
            this.meterCache.put(key, meter);
        }
        return meter;
    }
}