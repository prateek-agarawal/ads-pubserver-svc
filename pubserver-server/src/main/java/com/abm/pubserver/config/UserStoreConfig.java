package com.abm.pubserver.config;

import lombok.Data;

@Data
public class UserStoreConfig {
    String url;
    String isLoadBalancing;
    long timeoutMillis;
    String isTls;
}
