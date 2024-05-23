package com.abm.pubserver.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.Meter;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

import javax.inject.Inject;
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
    public Counter userStoreNRTUpdateFailureCount(String exception, Integer appId) {
        return (Counter) map.computeIfAbsent(Objects.hash("userStoreNRTUpdateFailureCount"),
                k -> meterApi.userStoreNRTUpdateFailureCount(exception, appId));
    }

    /**
     * Grpc Event Tracking counters
     */
    @Override
    public Counter grpcTrackingSvcCallCount(String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSvcCallCount", env),
                k -> meterApi.grpcTrackingSvcCallCount(env));
    }

    @Override
    public Counter grpcTrackingSvcSuccessCallCount(String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSvcSuccessCallCount", env),
                k -> meterApi.grpcTrackingSvcSuccessCallCount(env));
    }

    @Override
    public Counter grpcTrackingSvcFailedCallCount(String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSvcFailedCallCount", env),
                k -> meterApi.grpcTrackingSvcFailedCallCount(env));
    }

    @Override
    public Counter grpcTrackingSvcExceptionResponseCallCount(String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSvcExceptionResponseCallCount", env),
                k -> meterApi.grpcTrackingSvcExceptionResponseCallCount(env));
    }

    @Override
    public Counter grpcTrackingSvcNullResponseCallCount(String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSvcNullResponseCallCount", env),
                k -> meterApi.grpcTrackingSvcNullResponseCallCount(env));
    }

    @Override
    public Counter grpcTrackingCallCount(String apiName, String apiVersion, String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingCallCount", apiName, apiVersion, env),
                k -> meterApi.grpcTrackingCallCount(apiName, apiVersion, env));
    }

    @Override
    public Counter grpcTrackingSuccessCallCount(String apiName, String apiVersion, String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingSuccessCallCount", apiName, apiVersion, env),
                k -> meterApi.grpcTrackingSuccessCallCount(apiName, apiVersion, env));
    }

    @Override
    public Counter grpcTrackingFailedCallCount(String apiName, String apiVersion, String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingFailedCallCount", apiName, apiVersion, env),
                k -> meterApi.grpcTrackingFailedCallCount(apiName, apiVersion, env));
    }

    @Override
    public Counter grpcTrackingExceptionResponseCallCount(String apiName, String apiVersion, String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingExceptionResponseCallCount", apiName, apiVersion, env),
                k -> meterApi.grpcTrackingExceptionResponseCallCount(apiName, apiVersion, env));
    }

    @Override
    public Counter grpcTrackingNullResponseCallCount(String apiName, String apiVersion, String env) {
        return (Counter) map.computeIfAbsent(Objects.hash("grpcTrackingNullResponseCallCount", apiName, apiVersion, env),
                k -> meterApi.grpcTrackingNullResponseCallCount(apiName, apiVersion, env));
    }

    @Override
    public Counter spannerOperationCount(String networkName, String operation, String status) {
        return (Counter) map.computeIfAbsent(Objects.hash("spannerOperationCount", networkName, operation, status),
                k -> meterApi.spannerOperationCount(networkName, operation, status));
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
