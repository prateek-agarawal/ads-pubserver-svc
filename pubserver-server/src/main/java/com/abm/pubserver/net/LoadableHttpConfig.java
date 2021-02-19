package com.abm.pubserver.net;

import lombok.Data;

/**
 * This class is used to read the http config from the properties file.
 */
@Data
public class LoadableHttpConfig {
    private Integer maxRequestTime;
    private Integer maxIdleTime;
    private Integer maxParallelRequests;
    private String maxParallelLatchType;
    private Integer maxPendingRequests;
    private String executorType;
    private Integer executorFixedThreadPoolSize;
    private Integer taskExecutorQueueSize;
}
