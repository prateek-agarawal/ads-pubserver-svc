package com.abm.pubserver.cache;

import com.abm.pubserver.meters.CacheMeterApi;
import com.google.common.cache.RemovalListener;
import com.google.inject.Inject;

public class CacheManagerImpl implements CacheManager {

    private final CacheMeterApi cacheMeterApi;

    @Inject
    public CacheManagerImpl(CacheMeterApi cacheMeterApi) {
        this.cacheMeterApi = cacheMeterApi;
    }

    @Override
    public <K, V> LRUCache<K, V> newLRUCache(String cacheName) {
        return new LRUCacheImpl<>(cacheMeterApi, cacheName);
    }

    @Override
    public <K, V> LRUCache<K, V> newLRUCache(long expireAfterWriteInSecond, String cacheName) {
        return new LRUCacheImpl<>(expireAfterWriteInSecond, cacheMeterApi, cacheName);
    }

    @Override
    public <K, V> LRUCache<K, V> newLRUCache(long expireAfterWriteInSecond, RemovalListener<K, V> removalListener, String cacheName) {
        return new LRUCacheImpl<>(expireAfterWriteInSecond, removalListener, cacheMeterApi, cacheName);
    }


}
