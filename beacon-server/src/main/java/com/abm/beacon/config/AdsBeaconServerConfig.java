package com.abm.beacon.config;

import com.google.common.base.Strings;
import com.king.pflight.bootstrap.Environment;

import java.util.Map;

/**
 * Configuration for deployment of Beacon Server in given environment.
 */
public class AdsBeaconServerConfig {

    private int externalPort;

    private int internalPort;

    private String environment;

    private String schedulerOn;

    private String beaconConfSchedulerOn;

    private String beaconConfCronExpression;

    private String medConfSchedulerOn;

    private String medConfCronExpression;

    public int getExternalPort() {
        return externalPort;
    }

    public int getInternalPort() {
        return internalPort;
    }

    public String getEnvironment() {
        return environment;
    }

    public boolean isSchedulerOn() {  return Boolean.parseBoolean(schedulerOn); }

    public boolean isBeaconConfSchedulerOn() {
        return Boolean.parseBoolean(beaconConfSchedulerOn);
    }

    public String getBeaconConfCronExpression() {
        return beaconConfCronExpression;
    }

    public boolean isMedConfSchedulerOn() {
        return Boolean.parseBoolean(medConfSchedulerOn);
    }

    public String getMedConfCronExpression() {
        return medConfCronExpression;
    }

    public Environment getParsedEnvironment() {
        if (!Strings.isNullOrEmpty(getEnvironment())) {
            return Environment.valueOf(getEnvironment().toUpperCase());
        } else {
            return null;
        }
    }

}
