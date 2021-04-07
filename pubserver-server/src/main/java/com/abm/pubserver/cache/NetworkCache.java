package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.view.NetworkResult;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

import com.abm.mediation.cache.LRUCache;

@Slf4j
@Singleton
public class NetworkCache {
    private final LRUCache<Integer, NetworkResult> cache;

    @Inject
    public NetworkCache(CacheManager cacheManager) {
        this.cache = cacheManager.newLRUCache("NetworkCache");
    }

    public void put(Integer key, NetworkResult networkResult) {
        this.cache.put(key, networkResult);
    }

    public void putMultiple(Map<Integer, NetworkResult> networkResults) {

        this.cache.putMulti(networkResults);
    }

    public NetworkResult get(Integer k) {
        return this.cache.getIfPresent(k);
    }

    public void clear() {
        this.cache.invalidateAll();
    }
}