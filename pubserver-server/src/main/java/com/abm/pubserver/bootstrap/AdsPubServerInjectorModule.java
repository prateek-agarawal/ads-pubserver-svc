package com.abm.pubserver.bootstrap;

import com.abm.auction.bid.cache.BidCache;
import com.abm.auction.bid.cache.BidCacheImpl;
import com.abm.auction.bid.cache.BidCacheImplV2;
import com.abm.auction.bid.cache.BidCacheV2;
import com.abm.mediation.cache.CacheManager;
import com.abm.mediation.cache.CacheManagerImpl;
import com.abm.mediation.cache.CacheMeterApi;
import com.abm.mediation.cache.DistributedLock;
import com.abm.mediation.cache.DistributedLockImpl;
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
import com.abm.pubserver.service.UserstoreService;
import com.abm.pubserver.tracking.TrackingGrpcClientManager;
import com.abm.ssp.common.data.bigtable.repository.BidRepository;
import com.abm.ssp.common.data.config.SpannerConfig;
import com.abm.ssp.common.data.spanner.repository.SpannerRepository;
import com.abm.ssp.common.data.spanner.repository.SpannerRepositoryImpl;
import com.google.api.gax.grpc.InstantiatingGrpcChannelProvider;
import com.google.api.gax.rpc.TransportChannelProvider;
import com.google.cloud.bigtable.data.v2.stub.BigtableStubSettings;
import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.name.Named;
import com.google.inject.name.Names;
import com.king.metrics.metering.MeterApiResolver;
import com.king.pflight.bootstrap.application.ApplicationConfiguration;
import com.king.pflight.config.StaticConfig;
import com.timgroup.statsd.NonBlockingStatsDClient;
import com.timgroup.statsd.StatsDClient;
import io.grpc.netty.NettyChannelBuilder;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.epoll.Epoll;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.epoll.EpollSocketChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.NettyRuntime;
import io.netty.util.concurrent.DefaultThreadFactory;
import lombok.extern.slf4j.Slf4j;
import org.threeten.bp.Duration;

import java.util.Map;
import java.util.concurrent.ThreadFactory;

@Slf4j
@ApplicationConfiguration(module = AdsPubServerModule.class)
public class AdsPubServerInjectorModule extends AbstractModule {

    private final AdsPubServerConfig adsPubServerConfig;
    private final DatadogConfig datadogConfig;
    private final RedisClusterConfig redisClusterConfig;

    @Override
    protected void configure() {
        //Uncomment only for M1 Macs in local.
        //System.setProperty("io.lettuce.core.kqueue", "false");

        bind(BeaconConfigRefreshService.class).to(BeaconConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(BeaconConfigDownloader.class).to(BeaconConfigDownloaderImpl.class).in(Singleton.class);
        bind(MediationConfigRefreshService.class).to(MediationConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(MediationConfigDownloader.class).to(MediationConfigDownloaderImpl.class).in(Singleton.class);
        bind(PubServerScheduler.class).in(Singleton.class);
        bind(CacheableMetrics.class).in(Singleton.class);

        bind(BidCache.class).to(BidCacheImpl.class).in(Singleton.class);
        bind(BidCacheV2.class).to(BidCacheImplV2.class).in(Singleton.class);
        bind(BeaconCache.class).in(Singleton.class);
        bind(AppSetupCache.class).in(Singleton.class);
        bind(NetworkCache.class).in(Singleton.class);
        bind(CacheFacade.class).to(CacheFacadeImpl.class).in(Singleton.class);

        bind(DistributedLock.class).to(DistributedLockImpl.class).in(Singleton.class);

        bind(PubServerEventTracker.class).in(Singleton.class);
        bind(BridgeClientManager.class).to(BridgeClientManagerImpl.class).in(Singleton.class);
        bind(EventTrackingUtil.class).in(Singleton.class);

        bind(AsyncHttpFetcherProvider.class).to(KingHttpClientAsyncHttpFetcherProvider.class).in(Singleton.class);

        bindConstant().annotatedWith(Names.named("GCSPathIdentifier")).to(getGCSPathIdentifier(adsPubServerConfig.getEnvironment()));

        bind(RedisManager.class).to(RedisManagerImpl.class).in(Singleton.class);
        bind(RedisClientFactory.class).to(RedisClientFactoryImpl.class).in(Singleton.class);
        bind(CacheManager.class).to(CacheManagerImpl.class).in(Singleton.class);

        bind(UserstoreService.class).in(Singleton.class);

        // Grpc tracking manager
        bind(TrackingGrpcClientManager.class).in(Singleton.class);
    }

    private String getGCSPathIdentifier(String environment) {
        return "local".equalsIgnoreCase(environment) ? environment + "/" + System.getProperty("user.name") : environment;
    }

    public AdsPubServerInjectorModule(StaticConfig staticConfig) {
        this.adsPubServerConfig = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.datadogConfig = staticConfig.get("datadog", DatadogConfig.class);
        this.redisClusterConfig = staticConfig.get("redisConfig", RedisClusterConfig.class);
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
        String hostNameViaEnvironment = env.get("DD_DOGSTATSD_SOCKET");
        int port = datadogConfig.getPort();
        if (hostNameViaEnvironment != null && !hostNameViaEnvironment.isEmpty()) {
            hostName = hostNameViaEnvironment;
        }
        if (hostName.contains("dsd.socket")) {
            port = 0;
        }
        log.debug("statsd hostname {}", hostName);
        return new NonBlockingStatsDClient(datadogConfig.getPrefix(), hostName, port,
                datadogConfig.getConstantTags(), datadogConfig.getErrorHandler());
    }

    @Provides
    @Singleton
    public RedisClusterConfiguration getRedisClusterConfiguration() throws Exception {
        return redisClusterConfig.getRedisConfiguration();
    }

    @Provides
    @Singleton
    public TransportChannelProvider getGrpcChannelProvider(@Named("worker") EventLoopGroup eventLoopGroup) {
        InstantiatingGrpcChannelProvider.Builder transportProvider = BigtableStubSettings.defaultGrpcTransportProviderBuilder()
                .setPoolSize(32)
                .setMaxInboundMessageSize(256 * 1024 * 1024)
                .setKeepAliveTime(Duration.ofSeconds(30)) // sends ping in this interval
                .setKeepAliveTimeout(Duration.ofSeconds(10))
                .setChannelConfigurator(input -> {
                    NettyChannelBuilder nettyChannelBuilder = (NettyChannelBuilder) input;
                    nettyChannelBuilder.channelType(Epoll.isAvailable() ? EpollSocketChannel.class : NioSocketChannel.class);
                    nettyChannelBuilder.eventLoopGroup(eventLoopGroup);
                    nettyChannelBuilder.directExecutor();
                    return nettyChannelBuilder;
                });
        return transportProvider.build();
    }

    /**
     * Threads to poll new content from NIO.
     */
    @Provides
    @javax.inject.Singleton
    @Named("worker")
    public EventLoopGroup getWorkerEventLoop() {
        ThreadFactory threadFactory = new DefaultThreadFactory("netty-io-worker-elg", /* daemon= */ true);
        int cpuToThreadRatio = 2;
        int numEventLoops = NettyRuntime.availableProcessors() * cpuToThreadRatio;
        return Epoll.isAvailable() ? new EpollEventLoopGroup(numEventLoops, threadFactory) : new NioEventLoopGroup(numEventLoops, threadFactory);
    }

    @Provides
    @Singleton
    public BidRepository getBidRepository(TransportChannelProvider transportChannelProvider, StaticConfig staticConfig) {
        return new BidRepository(transportChannelProvider, staticConfig);
    }

    @Provides
    @Singleton
    public SpannerRepository getSpannerRepository(TransportChannelProvider transportChannelProvider, StaticConfig staticConfig) {
        SpannerConfig spannerConfig = staticConfig.get("spanner.bid-meta", SpannerConfig.class);
        return new SpannerRepositoryImpl(transportChannelProvider, spannerConfig);
    }
}
