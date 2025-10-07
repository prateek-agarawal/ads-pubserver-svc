package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.LRUCache;
import com.abm.mediation.view.AppSetupResult;
import lombok.extern.slf4j.Slf4j;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import java.util.Map;


@Slf4j
@Singleton
public class AppSetupCache {
    private final LRUCache<String, AppSetupResult> cache;

    @Inject
    public AppSetupCache(CacheManager cacheManager) {
        this.cache = cacheManager.newLRUCache("AppSetupCache");
    }

    public void put(String key, AppSetupResult appSetup) {
        this.cache.put(key, appSetup);
    }

    public void putMultiple(Map<String, AppSetupResult> appSetups) {

        this.cache.putMulti(appSetups);
    }

    public AppSetupResult get(String key) {
        return this.cache.getIfPresent(key);
    }

    public void clear() {
        this.cache.invalidateAll();
    }
}
