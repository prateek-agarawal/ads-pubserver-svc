package com.abm.pubserver.config;

public class CoreHttpClientConfig {
    private int taskExecutorQueueSize;
    private int httpCallbackExecutorThreads;
    private int connectionTimeoutMillis;

    public int getTaskExecutorQueueSize() {
        return taskExecutorQueueSize;
    }

    public int getHttpCallbackExecutorThreads() {
        return httpCallbackExecutorThreads;
    }

    public int getConnectionTimeoutMillis() {
        return connectionTimeoutMillis;
    }
    
}
