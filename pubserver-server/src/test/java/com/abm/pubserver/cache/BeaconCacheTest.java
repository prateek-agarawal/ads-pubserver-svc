package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.LRUCacheImpl;
import com.abm.pubserver.model.Beacon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;
import org.mockito.internal.util.reflection.FieldSetter;

import com.abm.mediation.cache.LRUCache;

public class BeaconCacheTest {

    private BeaconCache beaconCache;

    private LRUCache<Integer, Beacon> lruCache;

    private CacheManager cacheManager;

    @BeforeEach
    public void setup() throws NoSuchFieldException {

        cacheManager = mock(CacheManager.class);

        beaconCache = new BeaconCache(cacheManager);

        lruCache = mock(LRUCacheImpl.class);
        FieldSetter.setField(beaconCache, beaconCache.getClass().getDeclaredField("cache"), lruCache);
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
