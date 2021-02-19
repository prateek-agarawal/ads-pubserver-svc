package com.abm.pubserver.cache;

import com.abm.pubserver.meters.CacheMeterApi;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.RemovalListener;
import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Value;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
public class LRUCacheImpl<K, V> implements LRUCache<K, V> {

    private final Cache<K, V> lruCache;

    private final Counter lruReadCount;

    private final Counter lruMissReadCount;

    private final Counter lruWriteCount;

    private final Counter lruManualEvictCount;

    private final Value lruKeyCount;

    public LRUCacheImpl(long expireAfterWrite, RemovalListener<K, V> removalListener,
                        CacheMeterApi cacheMeterApi, @NonNull String cacheName) {
        CacheBuilder cacheBuilder = CacheBuilder.newBuilder();
        if (expireAfterWrite != 0L) {
            cacheBuilder.expireAfterWrite(expireAfterWrite, TimeUnit.SECONDS);
        }

        if (removalListener != null) {
            cacheBuilder.removalListener(removalListener);
        }

        this.lruCache = cacheBuilder.build();

        this.lruReadCount = cacheMeterApi.lruReadCount(cacheName);
        this.lruMissReadCount = cacheMeterApi.lruReadMissCount(cacheName);
        this.lruWriteCount = cacheMeterApi.lruWriteCount(cacheName);
        this.lruManualEvictCount = cacheMeterApi.lruManualEvictCount(cacheName);
        this.lruKeyCount = cacheMeterApi.lruKeyCount(cacheName);
    }

    public LRUCacheImpl(long expireAfterWrite, CacheMeterApi cacheMeterApi, @NonNull String cacheName) {
        this(expireAfterWrite, null, cacheMeterApi, cacheName);
    }

    public LRUCacheImpl(CacheMeterApi cacheMeterApi, @NonNull String cacheName) {
        this(0L, null, cacheMeterApi, cacheName);
    }

    @Override
    public V evict(K key) {
        V val = this.lruCache.getIfPresent(key);
        if (val != null) {
            this.lruCache.invalidate(key);
            lruManualEvictCount.incr();
        }
        lruKeyCount.set(lruCache.size());
        return val;
    }

    @Override
    public V getIfPresent(K key) {
        this.lruReadCount.incr();
        V value = this.lruCache.getIfPresent(key);
        if (value == null) {
            lruMissReadCount.incr();
        }
        return value;
    }

    @SafeVarargs
    @Override
    public final Map<K, V> getMulti(K... keys) {
        Map<K, V> keyValueMap = this.lruCache.getAllPresent(Arrays.asList(keys));
        lruReadCount.incr(keys.length);
        if (keyValueMap.size() != keys.length) {
            long missingEntryCount = keys.length - keyValueMap.size();
            lruMissReadCount.incr(missingEntryCount);
        }
        return keyValueMap;
    }

    @Override
    public void put(K key, V value) {
        this.lruCache.put(key, value);
        lruWriteCount.incr();
        lruKeyCount.set(lruCache.size());
    }

    @Override
    public void putMulti(Map<K, V> keyValues) {
        this.lruCache.putAll(keyValues);
        lruWriteCount.incr(keyValues.size());
        lruKeyCount.set(lruCache.size());
    }

    @Override
    public void invalidateAll() {
        long entrySize = lruCache.size();
        this.lruCache.invalidateAll();
        lruManualEvictCount.incr(entrySize);
        lruKeyCount.set(lruCache.size());
    }
}
