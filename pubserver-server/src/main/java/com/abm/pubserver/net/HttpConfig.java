package com.abm.pubserver.net;

/**
 * Config for a specific AsyncHttpFetcher
 * Values supplied here can be overridden in core.properties using core.http.[NAME].property
 * */
public interface HttpConfig {
    /**
     * The unique name of this config.
     */
    String name();

    /**
     * The max total time in ms for the request to complete, 0 = infinity
     * Property: core.http.[NAME].maxRequestTime
     */
    int getMaxRequestTime();

    /**
     * The max idle time in ms for an active requests, 0 = infinity
     * Property: core.http.[NAME].maxIdleTime
     */
    int getMaxIdleTime();

    /**
     * How many parallel requests should be allowed in parallel for this fetcher
     * Property: core.http.[NAME].maxParallelRequests
     */
    int getMaxParallelRequests();

    /**
     * Should the feeder thread wait on free request slot or should it evict directly
     * Property: core.http.[NAME].maxParallelLatchType : blocking | evicting
     */
    LatchType getMaxParallelLatchType();

    /**
     * How many created requests should be buffered before failing fast
     * Property: core.http.[NAME].maxPendingRequests
     */
    int getMaxPendingRequests();

    /**
     * Should a shared or a dedicated executor be used for the http callbacks
     * Property: core.http.[NAME].executorType : shared | dedicated
     */
    ExecutorType getExecutorType();

    /**
     * How many threads should the dedicated executor be limited too
     * Property: core.http.[NAME].executorFixedThreadPoolSize
     */
    int getExecutorFixedThreadPoolSize();

    /**
     * How many entries should be queued by the task executor
     */
    int getTaskExecutorQueueSize();


    enum ExecutorType {
        Shared,
        Dedicated
    }

    enum LatchType {
        Blocking,
        Evicting
    }
}

