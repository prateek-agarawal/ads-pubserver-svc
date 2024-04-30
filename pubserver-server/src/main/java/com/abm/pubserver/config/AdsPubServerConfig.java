package com.abm.pubserver.config;

import com.google.common.base.Strings;
import com.king.pflight.bootstrap.Environment;

/**
 * Configuration for deployment of Beacon Server in given environment.
 */
public class AdsPubServerConfig {

    private int externalPort;

    private int internalPort;

    private String environment;

    private String schedulerOn;

    private String beaconConfSchedulerOn;

    private String beaconConfCronExpression;

    private String medConfSchedulerOn;

    private String medConfCronExpression;

    private String spannerEvictionSchedulerOn;

    private String spannerEvictionCronExpression;

    private int vastProcessingOutlierTimeout;

    private String vastUsingUrlOn; //Should vast be fetched using url or generate vast wrapper

    private String vastFromMockServerOn; //Should vast be fetched from mock server or external server
    private BidMetaStorage[] readBidMetaFrom;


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

    public boolean isVastUsingUrlOn() {  return Boolean.parseBoolean(vastUsingUrlOn); }

    public boolean isVastFromMockServerOn() {  return Boolean.parseBoolean(vastFromMockServerOn); }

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

    public boolean isSpannerEvictionSchedulerOn(){
        return Boolean.parseBoolean(spannerEvictionSchedulerOn);
    }
    public String getSpannerEvictionCronExpression() {
        return spannerEvictionCronExpression;
    }

    public int getVastProcessingOutlierTimeout() {
        return vastProcessingOutlierTimeout;
    }

    public BidMetaStorage[] getReadBidMetaFrom() {
        return readBidMetaFrom;
    }

    public Environment getParsedEnvironment() {
        if (!Strings.isNullOrEmpty(getEnvironment())) {
            return Environment.valueOf(getEnvironment().toUpperCase());
        } else {
            return null;
        }
    }

}
