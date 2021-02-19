package com.abm.pubserver.config;

import com.abm.pubserver.net.HttpConfig;
import lombok.Setter;

@Setter
public class DefaultHttpConfig implements HttpConfig {
    private String name;
    private int maxRequestTime;
    private int maxIdleTime;
    private int maxParallelRequests;
    private String maxParallelLatchType;
    private int maxPendingRequests;
    private String executorType;
    private int executorFixedThreadPoolSize;
    private int taskExecutorQueueSize;

    @Override
    public String name() {
        return name;
    }

    @Override
    public int getMaxRequestTime() {
        return maxRequestTime;
    }

    @Override
    public int getMaxIdleTime() {
        return maxIdleTime;
    }

    @Override
    public int getMaxParallelRequests() {
        return maxParallelRequests;
    }

    @Override
    public LatchType getMaxParallelLatchType() {
        switch (maxParallelLatchType) {
            case "blocking":
                return LatchType.Blocking;
            case "evicting":
                return LatchType.Evicting;
        }
        throw new IllegalArgumentException("maxParallelLatchType value needs to be either blocking or evicting");
    }

    @Override
    public int getMaxPendingRequests() {
        return maxPendingRequests;
    }

    @Override
    public ExecutorType getExecutorType() {
        switch (executorType) {
            case "shared":
                return ExecutorType.Shared;
            case "dedicated":
                return ExecutorType.Dedicated;
        }

        throw new IllegalArgumentException("executorType value needs to be either shared or dedicated");
    }

    @Override
    public int getExecutorFixedThreadPoolSize() {
        return executorFixedThreadPoolSize;
    }

    @Override
    public int getTaskExecutorQueueSize() {
        return taskExecutorQueueSize;
    }
}
