package com.abm.pubserver.model;

import com.king.constants.EventParameters;
import lombok.Data;

@Data
public class GrpcEventTrackingRequest {
    private long sequenceId;
    private int appId;
    private String userId;
    private String apiKey;
    private String ifa;
    private long uACId;
    private String signInSource;
    private EventParameters eventParameters;
    private String customerEnv;

    public GrpcEventTrackingRequest(final long sequenceId, int appId, String userId, String apiKey, String ifa,
                                    long uACId, EventParameters eventParameters, String env, String signInSource) {
        this.sequenceId = sequenceId;
        this.appId = appId;
        this.userId = userId;
        this.ifa = ifa;
        this.apiKey = apiKey;
        this.uACId = uACId;
        this.eventParameters = eventParameters;
        this.customerEnv = env;
        this.signInSource = signInSource;
    }
}
