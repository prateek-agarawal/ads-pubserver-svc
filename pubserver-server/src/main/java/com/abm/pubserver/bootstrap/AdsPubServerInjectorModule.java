package com.abm.pubserver.bootstrap;

import com.abm.commons.pflight.ABMConfigLoader;
import com.abm.mediation.cache.BidCache;
import com.abm.mediation.cache.BidCacheImpl;
import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.CacheManagerImpl;
import com.abm.mediation.cache.CacheMeterApi;
import com.abm.mediation.config.ConfigLoader;
import com.abm.mediation.config.RedisClusterConfiguration;
import com.abm.mediation.redis.RedisClientFactory;
import com.abm.mediation.redis.RedisClientFactoryImpl;
import com.abm.mediation.redis.RedisManager;
import com.abm.mediation.redis.RedisManagerImpl;
import com.abm.pubserver.bridgesvc.BridgeClientManager;
import com.abm.pubserver.bridgesvc.BridgeClientManagerImpl;
import com.abm.pubserver.bridgesvc.EventTrackingUtil;
import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.BeaconCache;
import com.abm.pubserver.cache.CacheFacade;
import com.abm.pubserver.cache.CacheFacadeImpl;
import com.abm.pubserver.cache.NetworkCache;
import com.abm.pubserver.config.ABMBootConfig;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.DatadogConfig;
import com.abm.pubserver.config.RedisClusterConfig;
import com.abm.pubserver.downloader.BeaconConfigDownloader;
import com.abm.pubserver.downloader.BeaconConfigDownloaderImpl;
import com.abm.pubserver.downloader.MediationConfigDownloader;
import com.abm.pubserver.downloader.MediationConfigDownloaderImpl;
import com.abm.pubserver.meters.CacheableMetrics;
import com.abm.pubserver.meters.PubServerMeterApi;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.net.KingHttpClientAsyncHttpFetcherProvider;
import com.abm.pubserver.scheduler.PubServerScheduler;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshService;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshServiceImpl;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshService;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshServiceImpl;
import com.abm.ssp.common.data.bigtable.BidMetadata;
import com.abm.ssp.common.data.bigtable.client.SspBigtableDataClient;
import com.google.api.gax.grpc.InstantiatingGrpcChannelProvider;
import com.google.api.gax.rpc.TransportChannelProvider;
import com.google.cloud.bigtable.data.v2.stub.BigtableStubSettings;
import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.name.Names;
import com.king.metrics.metering.MeterApiResolver;
import com.king.pflight.bootstrap.application.ApplicationConfiguration;
import com.king.pflight.core.config.StaticConfig;
import com.timgroup.statsd.NonBlockingStatsDClient;
import com.timgroup.statsd.StatsDClient;
import lombok.extern.slf4j.Slf4j;
import org.threeten.bp.Duration;

import java.util.Map;

@Slf4j
@ApplicationConfiguration(module = AdsPubServerModule.class)
public class AdsPubServerInjectorModule extends AbstractModule {

    private static final StaticConfig localConfig = ConfigLoader.getStaticConfig();

    private static final AdsPubServerConfig adsPubServerConfig = localConfig.get("adspubserver", AdsPubServerConfig.class);

    private static final ABMBootConfig abmBootConfig = localConfig.get("abmBootConfig", ABMBootConfig.class);

    private static final DatadogConfig datadogConfig = localConfig.get("datadog", DatadogConfig.class);

    private static final RedisClusterConfig redisClusterConfig = localConfig.get("redisConfig", RedisClusterConfig.class);

    @Override
    protected void configure() {

        bind(BeaconConfigRefreshService.class).to(BeaconConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(BeaconConfigDownloader.class).to(BeaconConfigDownloaderImpl.class).in(Singleton.class);
        bind(MediationConfigRefreshService.class).to(MediationConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(MediationConfigDownloader.class).to(MediationConfigDownloaderImpl.class).in(Singleton.class);
        bind(PubServerScheduler.class).in(Singleton.class);
        bind(CacheableMetrics.class).in(Singleton.class);

        bind(BidCache.class).to(BidCacheImpl.class).in(Singleton.class);
        bind(BeaconCache.class).in(Singleton.class);
        bind(AppSetupCache.class).in(Singleton.class);
        bind(NetworkCache.class).in(Singleton.class);
        bind(CacheFacade.class).to(CacheFacadeImpl.class).in(Singleton.class);

        bind(PubServerEventTracker.class).in(Singleton.class);
        bind(BridgeClientManager.class).to(BridgeClientManagerImpl.class).in(Singleton.class);
        bind(EventTrackingUtil.class).in(Singleton.class);

        bind(AsyncHttpFetcherProvider.class).to(KingHttpClientAsyncHttpFetcherProvider.class).in(Singleton.class);

        bindConstant().annotatedWith(Names.named("GCSPathIdentifier")).to(getGCSPathIdentifier(AdsPubServerModule.ADS_PUB_SERVER_CONFIG.getEnvironment()));

        bind(RedisManager.class).to(RedisManagerImpl.class).in(Singleton.class);
        bind(RedisClientFactory.class).to(RedisClientFactoryImpl.class).in(Singleton.class);
        bind(CacheManager.class).to(CacheManagerImpl.class).in(Singleton.class);
    }

    private String getGCSPathIdentifier(String environment) {
        //return "local".equalsIgnoreCase(environment) ? environment + "/" + System.getProperty("user.name") : environment;
        return "qa";
    }

    @Provides
    @Singleton
    public StaticConfig createStaticConfig(ABMConfigLoader abmConfigLoader) {
        if (abmBootConfig.isUseLocalConfig()) {
            return localConfig;
        } else {
            return abmConfigLoader.load(adsPubServerConfig.getEnvironment(), abmBootConfig.getGcpProjectId(),
                    "adspubserver/" + adsPubServerConfig.getEnvironment() + "/application.properties", "application.properties");
        }
    }

    @Provides
    @Singleton
    public PubServerMeterApi getAdsBeaconMeterApi(MeterApiResolver resolver) {
        return resolver.meterApi(PubServerMeterApi.class);
    }

    @Provides
    @Singleton
    public CacheMeterApi getCacheMeterApi(MeterApiResolver resolver) {
        return resolver.meterApi(CacheMeterApi.class);
    }


    @Provides
    @Singleton
    public StatsDClient getStatsDclient() {

        Map<String, String> env = System.getenv();
        String hostName = datadogConfig.getHostname();
        String hostNameViaEnvironment = env.get("DD_AGENT_HOST");

        if (hostNameViaEnvironment != null && !hostNameViaEnvironment.isEmpty()) {
            hostName = hostNameViaEnvironment;
        }

        log.debug("statsd hostname {}", hostName);
        return new NonBlockingStatsDClient(datadogConfig.getPrefix(), hostName, datadogConfig.getPort(),
                datadogConfig.getConstantTags(), datadogConfig.getErrorHandler());
    }

    @Provides
    @Singleton
    public RedisClusterConfiguration getRedisClusterConfiguration() throws Exception {
        return redisClusterConfig.getRedisConfiguration();
    }

    @Provides
    @Singleton
    public TransportChannelProvider getGrpcChannelProvider() {
        InstantiatingGrpcChannelProvider.Builder transportProvider = BigtableStubSettings.defaultGrpcTransportProviderBuilder()
            .setPoolSize(32)
            .setMaxInboundMessageSize(256 * 1024 * 1024)
            .setKeepAliveTime(Duration.ofSeconds(30)) // sends ping in this interval
            .setKeepAliveTimeout(Duration.ofSeconds(10));
        return transportProvider.build();
    }

    @Provides
    @Singleton
    public SspBigtableDataClient getBidDataClient(
            TransportChannelProvider channelProvider) {

        // return new SspBigtableDataClient(channelProvider, auctionSvcConfig.getEnvironment(), "bid");

        return new SspBigtableDataClient(channelProvider, "test", "bid");
    }

    @Provides
    @Singleton
    public BidMetadata getBidMetadata(SspBigtableDataClient sspBigtableDataClient) {

        //  return new BidMetadata(sspBigtableDataClient, auctionSvcConfig.getEnvironment());

        return new BidMetadata(sspBigtableDataClient, "test");
    }
}
