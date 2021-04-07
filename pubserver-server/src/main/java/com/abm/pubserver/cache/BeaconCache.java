package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.pubserver.model.Beacon;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;

import com.abm.mediation.cache.LRUCache;


@Slf4j
@Singleton
public class BeaconCache {
    private final LRUCache<Integer, Beacon> cache;

    @Inject
    public BeaconCache(CacheManager cacheManager) {
        this.cache = cacheManager.newLRUCache("BeaconCache");
    }

    public void put(Integer key, Beacon beacon) {
        this.cache.put(key, beacon);
    }

    public void putMultiple(Map<Integer, Beacon> beacons) {

        this.cache.putMulti(beacons);
    }

    public Beacon get(Integer k) {
        return this.cache.getIfPresent(k);
    }

    public void clear() {
        this.cache.invalidateAll();
    }
}
