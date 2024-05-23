package com.abm.pubserver.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

@MeterPath("service")
public interface PubServerMeterApi {

    Counter invalidBeaconPixelEventsCount();

    Counter beaconPixelEventsCount();

    /**
     * Meters for Bridge Service call.
     * Calculate total, failed, and successful calls counts respectively.
     */
    Counter bridgeSvcCallCount();

    Counter bridgeSvcCallFailedCount();

    Counter bridgeSvcSuccessCount();

    Counter bridgeSvcRequestCount();

    Counter bridgeSvcFailedResponseCount();

    Counter bridgeSvcSuccessResponseCount();

    /**
     * Calculates the number of items in the Tracking Queue.
     */
    Value eventQueueValue();

    Counter apiRequestCount(@Name("api") String api, @Name("networkId") Integer networkId, @Name("appId") Integer appId);

    Counter requestReceivedCount(@Name("apiVersion") String apiVersion);

    Counter successResponseCount(@Name("apiVersion") String apiVersion);

    Counter failResponseCount(@Name("api") String api, @Name("networkId") Integer networkId, @Name("appId") Integer appId);

    Sampler serviceProcessingTime(@Name("api") String api, @Name("serviceName") String serviceName);

    //vast
    Counter vastSuccessResponseCount(@Name("networkId") Integer networkId, @Name("appId") Integer appId);

    Counter vastFailedResponseCount(@Name("networkId") Integer networkId, @Name("appId") Integer appId, @Name("cause") String cause);

    Counter vastProcessingTimeoutOutliers(@Name("networkId") Integer networkId, @Name("appId") Integer appId, @Name("cause") String cause);

    Counter vastRequestCount(@Name("networkId") Integer networkId, @Name("appId") Integer appId);

    Sampler vastCallProcessingTime();

    Counter userstoreNRTRequestEventCountByAppId(@Name("appId") Integer appId);

    Counter userstoreNRTInvalidRequestCount();

    Counter userStoreNRTUpdateFailureCount(@Name("exception") String status, @Name("appId") Integer appId);

    //grpc tracking events counts
    Counter grpcTrackingSvcCallCount(@Name("env") String env);

    Counter grpcTrackingSvcSuccessCallCount(@Name("env") String env);

    Counter grpcTrackingSvcFailedCallCount(@Name("env") String env);

    Counter grpcTrackingSvcExceptionResponseCallCount(@Name("env") String env);

    Counter grpcTrackingSvcNullResponseCallCount(@Name("env") String env);

    Counter grpcTrackingCallCount(@Name("api") String apiName, @Name("apiVersion") String apiVersion,
                                  @Name("env") String env);

    Counter grpcTrackingSuccessCallCount(@Name("api") String apiName, @Name("apiVersion") String apiVersion,
                                         @Name("env") String env);

    Counter grpcTrackingFailedCallCount(@Name("api") String apiName, @Name("apiVersion") String apiVersion,
                                        @Name("env") String env);

    Counter grpcTrackingExceptionResponseCallCount(@Name("api") String apiName, @Name("apiVersion") String apiVersion,
                                                   @Name("env") String env);

    Counter grpcTrackingNullResponseCallCount(@Name("api") String apiName, @Name("apiVersion") String apiVersion,
                                              @Name("env") String env);

    Counter spannerOperationCount(@Name("network") String networkName, @Name("op") String operation, @Name("status") String status);

    Sampler spannerOperationProcessingTime(@Name("network") String network, @Name("op") String operation);

    Counter bigtableOperationCount(@Name("network") String networkName, @Name("op") String operation, @Name("status") String status);

    Sampler bigtableOperationProcessingTime(@Name("network") String network, @Name("op") String operation);
}
