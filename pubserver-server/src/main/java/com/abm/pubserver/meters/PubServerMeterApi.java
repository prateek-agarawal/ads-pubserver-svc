package com.abm.pubserver.meters;

import com.king.metrics.metering.Counter;
import com.king.metrics.metering.MeterPath;
import com.king.metrics.metering.Name;
import com.king.metrics.metering.Sampler;
import com.king.metrics.metering.Value;

@MeterPath("service")
public interface PubServerMeterApi {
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

    Counter spannerOperationCount(@Name("network") String networkName, @Name("op") String operation, @Name("status") String status, @Name("sourceApi") String sourceApi);

    Sampler spannerOperationProcessingTime(@Name("network") String network, @Name("op") String operation);

    Counter bigtableOperationCount(@Name("network") String networkName, @Name("op") String operation, @Name("status") String status);

    Sampler bigtableOperationProcessingTime(@Name("network") String network, @Name("op") String operation);
}
