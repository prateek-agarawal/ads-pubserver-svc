package com.abm.beacon.bridgesvc;

import com.abm.beacon.config.BridgeClientConfig;
import com.abm.beacon.config.DefaultHttpConfig;
import com.abm.beacon.meters.AdsBeaconMeterApi;
import com.abm.beacon.net.AsyncHttpFetcher;
import com.abm.beacon.net.AsyncHttpFetcherProvider;
import com.abm.beacon.net.KingHttpResponse;
import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.king.metrics.metering.Counter;
import com.king.pflight.core.config.StaticConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.CompletableFuture;


@Singleton
public class BridgeClientManagerImpl implements BridgeClientManager {
    private static final Logger log = LoggerFactory.getLogger(BridgeClientManager.class);
    private final StaticConfig staticConfig;
    private final AsyncHttpFetcherProvider provider;
    private final BridgeSvcClient bridgeClient;
    // Meters
    Counter bridgeSvcCallCnt;
    Counter bridgeSvcCallFailedCnt;

    @Inject
    public BridgeClientManagerImpl(StaticConfig staticConfig, AsyncHttpFetcherProvider provider, AdsBeaconMeterApi meterApi) {
        this.staticConfig = staticConfig;
        this.provider = provider;
        this.bridgeClient = buildBridgeClient();
        // Meters
        this.bridgeSvcCallCnt = meterApi.bridgeSvcCallCount();
        this.bridgeSvcCallFailedCnt = meterApi.bridgeSvcCallFailedCount();

    }

    private BridgeSvcClient buildBridgeClient() {
        BridgeClientConfig bridgeConfig = staticConfig.get("bridgeclient", BridgeClientConfig.class);
        DefaultHttpConfig httpConfig = staticConfig.get("httpconfig.bridgesvcclient", DefaultHttpConfig.class);
        httpConfig.setName("bridgesvcconfig");
        AsyncHttpFetcher asyncHttpFetcher = provider.get(httpConfig);
        return new BridgeSvcClient(bridgeConfig, asyncHttpFetcher);
    }

    @Override
    public CompletableFuture<KingHttpResponse> doSecurePost(byte[] content){
        bridgeSvcCallCnt.incr();
        return bridgeClient.doSecurePost(content).exceptionally(ex -> {
            bridgeSvcCallFailedCnt.incr();
            log.error("Exception Happened when calling Bridge Service. {}", ex.getMessage());
            return null;
        });
    }

    @Override
    public CompletableFuture<KingHttpResponse> doPost(byte[] content) {
        bridgeSvcCallCnt.incr();
        return  bridgeClient.doPost(content).exceptionally(ex -> {
            bridgeSvcCallFailedCnt.incr();
            log.error("Exception Happened when calling Bridge Service. {}", ex.getMessage());
            return null;
        });
    }
}