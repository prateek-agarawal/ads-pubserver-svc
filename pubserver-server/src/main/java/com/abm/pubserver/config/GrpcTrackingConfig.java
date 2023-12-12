package com.abm.pubserver.config;

import com.king.pflight.config.StaticConfigPrefix;
import lombok.Data;

@Data
@StaticConfigPrefix("tracking.grpc")
public class GrpcTrackingConfig {
    private String address;
    private boolean enabled;
}
