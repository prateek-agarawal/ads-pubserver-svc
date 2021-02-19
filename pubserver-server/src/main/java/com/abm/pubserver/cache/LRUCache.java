package com.abm.pubserver.cache;

import java.util.Map;

public interface LRUCache<K, V> {

    V evict(K key);

    V getIfPresent(K key);

    Map<K, V> getMulti(K... keys);

    void put(K key, V value);

    void putMulti(Map<K, V> keyValues);

    void invalidateAll();
}

