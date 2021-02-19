package com.abm.pubserver.config;

public class ABMBootConfig {
    private String gcpProjectId;
    private String gcpLocationId;
    private String gcpKmsKeyRingId;
    private String gcpKmsKey;


    private String useLocalConfig;

    public String getGcpProjectId() {
        return gcpProjectId;
    }

    public boolean isUseLocalConfig() {
        return Boolean.parseBoolean(useLocalConfig);
    }

    public String getGcpLocationId() {
        return gcpLocationId;
    }

    public String getGcpKmsKeyRingId() {
        return gcpKmsKeyRingId;
    }

    public String getGcpKmsKey() {
        return gcpKmsKey;
    }
}
