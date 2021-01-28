package com.abm.beacon.bootstrap;

import com.abm.beacon.bridgesvc.BeaconServerEventTracker;
import com.abm.beacon.cache.AppSetupCache;
import com.abm.beacon.cache.BeaconCache;
import com.abm.beacon.cache.CacheManager;
import com.abm.beacon.cache.CacheManagerImpl;
import com.abm.beacon.config.DatadogConfig;
import com.abm.beacon.downloader.MediationConfigDownloader;
import com.abm.beacon.downloader.MediationConfigDownloaderImpl;
import com.abm.beacon.meters.CacheMeterApi;
import com.abm.beacon.net.AsyncHttpFetcherProvider;
import com.abm.beacon.bridgesvc.BridgeClientManager;
import com.abm.beacon.bridgesvc.BridgeClientManagerImpl;
import com.abm.beacon.net.KingHttpClientAsyncHttpFetcherProvider;
import com.abm.beacon.config.ABMBootConfig;
import com.abm.beacon.config.AdsBeaconServerConfig;
import com.abm.beacon.downloader.BeaconConfigDownloader;
import com.abm.beacon.downloader.BeaconConfigDownloaderImpl;
import com.abm.beacon.bridgesvc.EventTrackingUtil;
import com.abm.beacon.meters.AdsBeaconMeterApi;
import com.abm.beacon.scheduler.BeaconScheduler;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshServiceImpl;
import com.abm.beacon.scheduler.service.MediationConfigRefreshService;
import com.abm.beacon.scheduler.service.MediationConfigRefreshServiceImpl;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

@Slf4j
@ApplicationConfiguration(module = AdsBeaconServerModule.class)
public class AdsBeaconServerInjectorModule extends AbstractModule {

    private static final StaticConfig localConfig = StaticConfigReader.load();

    private static final AdsBeaconServerConfig adsBeaconServerConfig = localConfig.get("adsbeaconserver", AdsBeaconServerConfig.class);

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

        bindConstant().annotatedWith(Names.named("GCSPathIdentifier")).to(getGCSPathIdentifier(AdsBeaconServerModule.adsBeaconServerConfig.getEnvironment()));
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
            return abmConfigLoader.load(adsBeaconServerConfig.getEnvironment(), abmBootConfig.getGcpProjectId(),
                    "adsbeaconserver/" + adsBeaconServerConfig.getEnvironment() + "/application.properties", "application.properties");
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
