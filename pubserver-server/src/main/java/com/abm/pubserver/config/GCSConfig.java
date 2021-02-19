package com.abm.pubserver.config;

public class GCSConfig {

    private String projectId;
    private String scope;
    private String bucket;
    private String credentialPath;

    public String getProjectId() {
        return projectId;
    }

    public String getScope() {
        return scope;
    }

    public String getBucket() {
        return bucket;
    }

    public String getCredentialPath() {
        return credentialPath;
    }

    @Override
    public String toString() {
        return "GCSConfig{" +
                "projectId='" + projectId + '\'' +
                ", scope='" + scope + '\'' +
                ", bucket='" + bucket + '\'' +
                ", credentialPath='" + credentialPath + '\'' +
                '}';
    }
}
