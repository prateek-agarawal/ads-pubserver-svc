package com.abm.pubserver.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Meter;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

import javax.inject.Inject;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class CacheableMetrics implements PubServerMeterApi{

    private final Map<Integer, Meter> map = new ConcurrentHashMap<>();
    private PubServerMeterApi meterApi;

    @Inject
    public CacheableMetrics(PubServerMeterApi pubServerMeterApi){
        this.meterApi = pubServerMeterApi;
    }
    @Override
    public Counter invalidBeaconPixelEventsCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("invalidBeaconPixelEventsCount"),
                k -> meterApi.invalidBeaconPixelEventsCount());
    }

    @Override
    public Counter beaconPixelEventsCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("beaconPixelEventsCount"),
                k -> meterApi.beaconPixelEventsCount());
    }

    @Override
    public Counter bridgeSvcCallCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcCallCount"),
                k -> meterApi.bridgeSvcCallCount());
    }

    @Override
    public Counter bridgeSvcCallFailedCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcCallFailedCount"),
                k -> meterApi.bridgeSvcCallFailedCount());
    }

    @Override
    public Counter bridgeSvcSuccessCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcSuccessCount"),
                k -> meterApi.bridgeSvcSuccessCount());
    }

    @Override
    public Counter bridgeSvcRequestCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcRequestCount"),
                k -> meterApi.bridgeSvcRequestCount());
    }

    @Override
    public Counter bridgeSvcFailedResponseCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcFailedResponseCount"),
                k -> meterApi.bridgeSvcFailedResponseCount());
    }

    @Override
    public Counter bridgeSvcSuccessResponseCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("bridgeSvcSuccessResponseCount"),
                k -> meterApi.bridgeSvcSuccessResponseCount());
    }

    @Override
    public Value eventQueueValue() {
        return (Value) map.computeIfAbsent(Objects.hash("eventQueueValue"),
                k -> meterApi.eventQueueValue());
    }

    @Override
    public Counter apiRequestCount(String api) {
        return (Counter) map.computeIfAbsent(Objects.hash("apiRequestCount", api),
                k -> meterApi.apiRequestCount(api));
    }

    @Override
    public Counter requestReceivedCount(String apiVersion) {
        return (Counter) map.computeIfAbsent(Objects.hash("requestReceivedCount", apiVersion),
                k -> meterApi.requestReceivedCount(apiVersion));
    }

    @Override
    public Counter successResponseCount(String apiVersion) {
        return (Counter) map.computeIfAbsent(Objects.hash("successResponseCount", apiVersion),
                k -> meterApi.successResponseCount(apiVersion));
    }

    @Override
    public Counter failResponseCount(String apiVersion) {
        return (Counter) map.computeIfAbsent(Objects.hash("failResponseCount", apiVersion),
                k -> meterApi.failResponseCount(apiVersion));
    }

    @Override
    public Sampler serviceProcessingTime(String api, String serviceName) {
        return (Sampler) map.computeIfAbsent(Objects.hash("serviceProcessingTime", api, serviceName),
                k -> meterApi.serviceProcessingTime(api, serviceName));
    }

    @Override
    public Counter vastSuccessResponseCount(Integer networkId, Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("vastSuccessResponseCount", networkId, appId),
                k -> meterApi.vastSuccessResponseCount(networkId, appId));
    }

    @Override
    public Counter vastFailedResponseCount(Integer networkId, Integer appId, String cause) {
        return (Counter) map.computeIfAbsent(Objects.hash("vastFailedResponseCount", networkId, appId, cause),
                k -> meterApi.vastFailedResponseCount(networkId, appId, cause));
    }

    @Override
    public Counter vastProcessingTimeoutOutliers(Integer networkId, Integer appId, String cause) {
        return (Counter) map.computeIfAbsent(Objects.hash("vastProcessingTimeoutOutliers", networkId, appId, cause),
                k -> meterApi.vastProcessingTimeoutOutliers(networkId, appId, cause));
    }

    @Override
    public Counter vastRequestCount(Integer networkId, Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("vastRequestCount", networkId, appId),
                k -> meterApi.vastRequestCount(networkId, appId));
    }

    @Override
    public Sampler vastCallProcessingTime() {
        return (Sampler) map.computeIfAbsent(Objects.hash("vastCallProcessingTime"),
                k -> meterApi.vastCallProcessingTime());
    }
    @Override
    public Counter userstoreNRTRequestEventCountByAppId(Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("userstoreNRTRequestEventCountByAppId"),
                k -> meterApi.userstoreNRTRequestEventCountByAppId(appId));
    }

    @Override
    public Counter userstoreNRTInvalidRequestCount() {
        return (Counter) map.computeIfAbsent(Objects.hash("userstoreNRTInvalidRequestCount"),
                k -> meterApi.userstoreNRTInvalidRequestCount());
    }
    @Override
    public Counter userStoreNRTUpdateFailureCount(String exception,Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("userStoreNRTUpdateFailureCount"),
                k -> meterApi.userStoreNRTUpdateFailureCount(exception,appId));
    }


}
