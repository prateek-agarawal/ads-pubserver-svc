package com.abm.pubserver.bridgesvc;

import com.abm.pubserver.config.BridgeClientConfig;
import com.abm.pubserver.config.DefaultHttpConfig;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.net.AsyncHttpFetcher;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.net.KingHttpResponse;
import com.google.inject.Inject;
import com.google.inject.Singleton;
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
    private final CacheableMetrics metrics;

    @Inject
    public BridgeClientManagerImpl(StaticConfig staticConfig, AsyncHttpFetcherProvider provider, CacheableMetrics metrics) {
        this.staticConfig = staticConfig;
        this.provider = provider;
        this.bridgeClient = buildBridgeClient();
        this.metrics = metrics;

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
        metrics.bridgeSvcCallCount().incr();
        return bridgeClient.doSecurePost(content).exceptionally(ex -> {
            metrics.bridgeSvcCallFailedCount().incr();
            log.error("Exception Happened when calling Bridge Service. {}", ex.getMessage());
            return null;
        });
    }

    @Override
    public CompletableFuture<KingHttpResponse> doPost(byte[] content) {
        metrics.bridgeSvcCallCount().incr();
        return  bridgeClient.doPost(content).exceptionally(ex -> {
            metrics.bridgeSvcCallFailedCount().incr();
            log.error("Exception Happened when calling Bridge Service. {}", ex.getMessage());
            return null;
        });
    }
}