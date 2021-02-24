package com.abm.pubserver.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@NoArgsConstructor
@Data
@AllArgsConstructor
public class AppSetupResult {

    private Integer mediationTimeout;
    private Integer cacheTimeout;
    private Integer globalFrequencyLimit;
    private Integer globalFrequencyPeriod;
    private Integer pacingLimit;
    private Integer pacingPeriod;

    private Integer publisherId;
    private String publisherName;
    private String publisherDisplayName;
    private String bundleId;
    private String platform;
    private String packageName;
    private Integer abmAppId;
    private Integer appSetupId;
    private String appName;
    private String customerEnv;
    private Integer kingAppId;
    private Map<Long, Placement> placements;
    private Map<String, String> kv;
    private Map<String, String> platformKv;
}
