package com.abm.pubserver.net;

import com.google.inject.Inject;
import com.king.pflight.core.config.StaticConfig;

/**
 * This class creates a HttpConfig and sets its fields. It gets the field values from the properties file first, and if
 * it doesn't exist, then it gets it from the passed in HttpConfig defaultHttpConfig.
 */
public class DelegatingHttpConfig implements HttpConfig {
    public static final String PREFIX = "httpconfig.";
    private LoadableHttpConfig httpConfig;
    private final HttpConfig defaultHttpConfig;
    private final String name;
    private final String prefix;

    @Inject
    public DelegatingHttpConfig(HttpConfig defaultHttpConfig, String name, StaticConfig config) {
        this.defaultHttpConfig = defaultHttpConfig;
        this.name = name;
        this.prefix = PREFIX + name;
        httpConfig = config.get(prefix, LoadableHttpConfig.class);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public int getMaxRequestTime() {
        return httpConfig.getMaxRequestTime() == null ? defaultHttpConfig.getMaxRequestTime() : httpConfig.getMaxRequestTime();
    }

    @Override
    public int getMaxIdleTime() {
        return httpConfig.getMaxIdleTime() == null ? defaultHttpConfig.getMaxIdleTime() : httpConfig.getMaxIdleTime();
    }

    @Override
    public int getMaxParallelRequests() {
        return httpConfig.getMaxParallelRequests() == null ? defaultHttpConfig.getMaxParallelRequests() : httpConfig.getMaxParallelRequests();
    }

    @Override
    public LatchType getMaxParallelLatchType() {
        String queueLatchTypeString = httpConfig.getMaxParallelLatchType();

        if (queueLatchTypeString == null) {
            return defaultHttpConfig.getMaxParallelLatchType();
        }

        switch (queueLatchTypeString) {
            case "blocking":
                return LatchType.Blocking;
            case "evicting":
                return LatchType.Evicting;
        }

        throw new IllegalArgumentException(prefix + ".maxParallelLatchType value needs to be either blocking or counting");
    }

    @Override
    public int getMaxPendingRequests() {
        return httpConfig.getMaxPendingRequests() == null ? defaultHttpConfig.getMaxParallelRequests() : httpConfig.getMaxPendingRequests();
    }

    @Override
    public ExecutorType getExecutorType() {
        String executorType = httpConfig.getExecutorType();
        if (executorType == null) {
            return defaultHttpConfig.getExecutorType();
        }
        switch (executorType) {
            case "shared":
                return ExecutorType.Shared;
            case "dedicated":
                return ExecutorType.Dedicated;
        }

        throw new IllegalArgumentException(prefix + ".executorType value needs to be either shared or dedicated");
    }

    @Override
    public int getExecutorFixedThreadPoolSize() {
        return httpConfig.getExecutorFixedThreadPoolSize() == null ? defaultHttpConfig.getExecutorFixedThreadPoolSize() : httpConfig.getExecutorFixedThreadPoolSize();
    }

    @Override
    public int getTaskExecutorQueueSize() {
        return httpConfig.getTaskExecutorQueueSize() == null ? defaultHttpConfig.getTaskExecutorQueueSize() : httpConfig.getTaskExecutorQueueSize();
    }
}

