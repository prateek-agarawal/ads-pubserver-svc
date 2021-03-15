package com.abm.pubserver.cache;

import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.LRUCache;
import com.abm.mediation.cache.LRUCacheImpl;
import com.abm.mediation.view.AppSetupResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.internal.util.reflection.FieldSetter;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


public class AppSetupCacheTest {

    private AppSetupCache appSetupCache;

    private LRUCache<String, AppSetupResult> lruCache;

    private CacheManager cacheManager;

    @BeforeEach
    public void setup() throws NoSuchFieldException {

        cacheManager = mock(CacheManager.class);

        appSetupCache = new AppSetupCache(cacheManager);

        lruCache = mock(LRUCacheImpl.class);
        FieldSetter.setField(appSetupCache, appSetupCache.getClass().getDeclaredField("cache"), lruCache);
    }

    @Test
    public void cacheEntryTest() {
        AppSetupResult appSetupResult = new AppSetupResult();
        appSetupResult.setKingAppId(123);

        when(lruCache.getIfPresent("xyz")).thenReturn(appSetupResult);

        appSetupCache.put("xyz", appSetupResult);
        AppSetupResult appSetupResultResponse = appSetupCache.get("xyz");
        assertNotNull(appSetupResultResponse);
    }
}
