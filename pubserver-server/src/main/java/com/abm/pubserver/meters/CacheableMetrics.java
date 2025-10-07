package com.abm.pubserver.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Meter;
import com.king.metrics.metering.Sampler;

import com.google.inject.Inject;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class CacheableMetrics implements PubServerMeterApi {

    private final Map<Integer, Meter> map = new ConcurrentHashMap<>();
    private PubServerMeterApi meterApi;

    @Inject
    public CacheableMetrics(PubServerMeterApi pubServerMeterApi) {
        this.meterApi = pubServerMeterApi;
    }

    @Override
    public Counter apiRequestCount(String api, Integer networkId, Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("apiRequestCount", api, networkId, appId),
                k -> meterApi.apiRequestCount(api, networkId, appId));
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
    public Counter failResponseCount(String api, Integer networkId, Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("failResponseCount", api, networkId, appId),
                k -> meterApi.failResponseCount(api, networkId, appId));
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
    public Counter spannerOperationCount(String networkName, String operation, String status, String sourceApi) {
        return (Counter) map.computeIfAbsent(Objects.hash("spannerOperationCount", networkName, operation, status, sourceApi),
                k -> meterApi.spannerOperationCount(networkName, operation, status, sourceApi));
    }

    @Override
    public Sampler spannerOperationProcessingTime(String network, String operation) {
        return (Sampler) map.computeIfAbsent(Objects.hash("spannerOperationProcessingTime", network, operation),
                k -> meterApi.spannerOperationProcessingTime(network, operation));
    }

    @Override
    public Counter bigtableOperationCount(String networkName, String operation, String status) {
        return (Counter) map.computeIfAbsent(Objects.hash("bigtableOperationCount", networkName, operation, status),
                k -> meterApi.bigtableOperationCount(networkName, operation, status));
    }

    @Override
    public Sampler bigtableOperationProcessingTime(String network, String operation) {
        return (Sampler) map.computeIfAbsent(Objects.hash("bigtableOperationProcessingTime", network, operation),
                k -> meterApi.bigtableOperationProcessingTime(network, operation));
    }
}
