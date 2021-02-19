package com.abm.pubserver.cache;

import com.google.common.cache.RemovalListener;

public interface CacheManager {

    <K, V> LRUCache<K, V> newLRUCache(String cacheName);

    <K, V> LRUCache<K, V> newLRUCache(long expireAfterWriteInSecond, String cacheName);

    <K, V> LRUCache<K, V> newLRUCache(long expireAfterWriteInSecond, RemovalListener<K, V> removalListener, String cacheName);

}
