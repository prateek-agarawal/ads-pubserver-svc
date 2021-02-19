package com.abm.pubserver.net;

import lombok.Data;

@Data
public class CoreHttpConfig {
    private Integer callbackExecutorThreads;
    private Integer nioThreads;
    private Integer keepAliveTimeout;
    private Boolean acceptCompressedResponse;
    private Integer taskExecutorQueueSize;
}
