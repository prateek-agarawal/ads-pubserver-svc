package com.abm.pubserver.config;

import lombok.Data;


@Data
public class TrackingConfig {
    private int eventQueueSize;
    private int reservedSpace;
    private int batchSize;
    private int baseSleepTime;
    private int trackerPoolSize;
}
