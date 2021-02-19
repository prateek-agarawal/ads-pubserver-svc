package com.abm.pubserver.bootstrap;

import com.abm.pubserver.bridgesvc.BeaconServerEventTracker;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.BeaconCache;
import com.abm.pubserver.cache.CacheManager;
import com.abm.pubserver.cache.CacheManagerImpl;
import com.abm.pubserver.config.DatadogConfig;
import com.abm.pubserver.downloader.MediationConfigDownloader;
import com.abm.pubserver.downloader.MediationConfigDownloaderImpl;
import com.abm.pubserver.meters.CacheMeterApi;
import com.abm.pubserver.net.AsyncHttpFetcherProvider;
import com.abm.pubserver.bridgesvc.BridgeClientManager;
import com.abm.pubserver.bridgesvc.BridgeClientManagerImpl;
import com.abm.pubserver.net.KingHttpClientAsyncHttpFetcherProvider;
import com.abm.pubserver.config.ABMBootConfig;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.downloader.BeaconConfigDownloader;
import com.abm.pubserver.downloader.BeaconConfigDownloaderImpl;
import com.abm.pubserver.bridgesvc.EventTrackingUtil;
import com.abm.pubserver.meters.AdsBeaconMeterApi;
import com.abm.pubserver.scheduler.BeaconScheduler;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshService;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshServiceImpl;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshService;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshServiceImpl;
import com.abm.commons.pflight.ABMConfigLoader;
import com.google.inject.AbstractModule;
import com.google.inject.Provides;
import com.google.inject.Singleton;
import com.google.inject.name.Names;
import com.king.metrics.metering.MeterApiResolver;
import com.king.pflight.bootstrap.application.ApplicationConfiguration;
import com.king.pflight.core.config.StaticConfig;
import com.king.pflight.core.config.StaticConfigReader;
import com.timgroup.statsd.NonBlockingStatsDClient;
import com.timgroup.statsd.StatsDClient;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;

@Slf4j
@ApplicationConfiguration(module = AdsPubServerModule.class)
public class AdsPubServerInjectorModule extends AbstractModule {

    private static final StaticConfig localConfig = StaticConfigReader.load();

    private static final AdsPubServerConfig adsPubServerConfig = localConfig.get("adspubserver", AdsPubServerConfig.class);

    private static final ABMBootConfig abmBootConfig = localConfig.get("abmBootConfig", ABMBootConfig.class);

    private static final DatadogConfig datadogConfig = localConfig.get("datadog", DatadogConfig.class);

    @Override
    protected void configure() {

        bind(BeaconConfigRefreshService.class).to(BeaconConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(BeaconConfigDownloader.class).to(BeaconConfigDownloaderImpl.class).in(Singleton.class);
        bind(MediationConfigRefreshService.class).to(MediationConfigRefreshServiceImpl.class).in(Singleton.class);
        bind(MediationConfigDownloader.class).to(MediationConfigDownloaderImpl.class).in(Singleton.class);
        bind(BeaconScheduler.class).in(Singleton.class);

        bind(CacheManager.class).to(CacheManagerImpl.class).in(Singleton.class);
        bind(BeaconCache.class).in(Singleton.class);
        bind(AppSetupCache.class).in(Singleton.class);

        bind(BeaconServerEventTracker.class).in(Singleton.class);
        bind(BridgeClientManager.class).to(BridgeClientManagerImpl.class).in(Singleton.class);
        bind(EventTrackingUtil.class).in(Singleton.class);

        bind(AsyncHttpFetcherProvider.class).to(KingHttpClientAsyncHttpFetcherProvider.class).in(Singleton.class);

        bindConstant().annotatedWith(Names.named("GCSPathIdentifier")).to(getGCSPathIdentifier(AdsPubServerModule.ADS_PUB_SERVER_CONFIG.getEnvironment()));
    }

    private String getGCSPathIdentifier(String environment) {
        return "local".equalsIgnoreCase(environment) ? environment + "/" + System.getProperty("user.name") : environment;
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
    public AdsBeaconMeterApi getAdsBeaconMeterApi(MeterApiResolver resolver) {
        return resolver.meterApi(AdsBeaconMeterApi.class);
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
}
