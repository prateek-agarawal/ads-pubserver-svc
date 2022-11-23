package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.LRUCache;
import com.abm.mediation.cache.LRUCacheImpl;
import com.abm.mediation.view.Beacon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.apache.commons.lang3.reflect.FieldUtils.writeField;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

public class BeaconCacheTest {

    private BeaconCache beaconCache;

    private LRUCache<Integer, Beacon> lruCache;

    private CacheManager cacheManager;

    @BeforeEach
    public void setup() throws IllegalAccessException {

        cacheManager = mock(CacheManager.class);

        beaconCache = new BeaconCache(cacheManager);

        lruCache = mock(LRUCacheImpl.class);
        writeField(beaconCache, "cache", lruCache, true);
    }

    @Test
    public void cacheEntryTest() {
        Beacon beacon = new Beacon();
        beacon.setBeaconId(123);
        beacon.setEventType("Survey");

        when(lruCache.getIfPresent(123)).thenReturn(beacon);

        beaconCache.put(123, beacon);
        Beacon beaconResponse = beaconCache.get(123);
        assertNotNull(beaconResponse);
    }
}
