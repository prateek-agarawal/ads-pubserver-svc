package com.abm.pubserver.bootstrap;

import com.abm.pubserver.config.ABMBootConfig;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.CoreHttpClientConfig;
import com.abm.commons.pflight.bootstrap.ABMConfigModule;
import com.abm.commons.pflight.bootstrap.ABMConfigModuleConfiguration;
import com.king.metrics.util.TimeScale;
import com.king.pflight.bootstrap.application.Application;
import com.king.pflight.bootstrap.application.DependsOn;
import com.king.pflight.bootstrap.application.EmptyConfigurationModule;
import com.king.pflight.core.bootstrap.CoreModule;
import com.king.pflight.cache.bootstrap.CacheModule;
import com.king.pflight.core.bootstrap.CoreModuleConfiguration;
import com.king.pflight.core.config.StaticConfig;
import com.king.pflight.core.config.StaticConfigReader;
import com.king.pflight.http.client.bootstrap.HttpClientModule;
import com.king.pflight.http.client.bootstrap.HttpClientModuleConfiguration;
import com.king.pflight.http.rest.bootstrap.HttpRestModule;
import com.king.pflight.http.server.bootstrap.HttpServerModule;
import com.king.pflight.config.bootstrap.LocalConfigModule;
import com.king.pflight.service.bootstrap.KingServiceModule;
import com.king.pflight.http.server.bootstrap.HttpServerModuleConfiguration;
import com.king.pflight.http.rest.bootstrap.HttpRestModuleConfiguration;
import com.king.pflight.service.bootstrap.KingServiceModuleConfiguration;
import com.king.constants.KingApp;
import com.king.service.api.ComponentHealth;
import com.king.service.api.ComponentStatus;

import com.abm.pubserver.AdsPubServer;

@DependsOn({
    CacheModule.class,
    HttpRestModule.class,
    HttpServerModule.class,
    LocalConfigModule.class,
    HttpClientModule.class,
    KingServiceModule.class,
    ABMConfigModule.class
})
public class AdsPubServerModule implements EmptyConfigurationModule {

    private static final StaticConfig staticConfig = StaticConfigReader.load();
    static final AdsPubServerConfig ADS_PUB_SERVER_CONFIG = staticConfig.get("adspubserver", AdsPubServerConfig.class);
    static final ABMBootConfig abmBootConfig = staticConfig.get("abmBootConfig", ABMBootConfig.class);
    static final CoreHttpClientConfig coreHttpClientConfig = staticConfig.get("core.httpclient", CoreHttpClientConfig.class);

    @Override
    public void configure(Application application) {
        application
            .configure(CoreModule.class, this::configureCoreModule)
            .configure(KingServiceModule.class, this::configureKingService)
            .configure(HttpServerModule.class, this::configureHttpServer)
            .configure(HttpServerModule.class, this::configureHttpServerForInternal)
            .configure(ABMConfigModule.class, this::configureABMConfigModule)
            .configure(HttpClientModule.class, this::configureHttpClientModule)
            .configure(HttpRestModule.class, this::configureHttpRest)
            .manage(AdsPubServerModuleLifeCycle.class);
    }

    private void configureHttpClientModule(HttpClientModuleConfiguration httpClientModuleConfiguration) {
        httpClientModuleConfiguration.taskExecutorQueueSize(coreHttpClientConfig.getTaskExecutorQueueSize())
                .httpCallbackExecutorThreads(coreHttpClientConfig.getHttpCallbackExecutorThreads())
                .connectionTimeoutMillis(coreHttpClientConfig.getConnectionTimeoutMillis());
    }

    private void configureCoreModule(CoreModuleConfiguration coreModuleConfiguration) {
        coreModuleConfiguration.kingApp(KingApp.ADSBEACONSERVER)
                .metrics().meterStoreRefresh(TimeScale.SECOND);
    }

    private void configureKingService(KingServiceModuleConfiguration configuration) {
        configuration
            .bootstrapClass(AdsPubServer.class)
            .addHealthCheck("adspubserver", () -> ComponentHealth.from(ComponentStatus.ONLINE));
    }

    private void configureHttpServer(HttpServerModuleConfiguration configuration) {
        configuration
                .external()
                .port(ADS_PUB_SERVER_CONFIG.getExternalPort());
    }

    private void configureHttpServerForInternal(HttpServerModuleConfiguration configuration) {
        configuration
                .internal()
                .port(ADS_PUB_SERVER_CONFIG.getInternalPort());
    }

    private void configureHttpRest(HttpRestModuleConfiguration configuration) {
        configuration
            .external()
            .application("")
            .packages("com.abm.pubserver.resources");
    }

    private void configureABMConfigModule(ABMConfigModuleConfiguration configuration) {
        configuration
                .gcpProjectId(abmBootConfig.getGcpProjectId())
                .gcpLocationId(abmBootConfig.getGcpLocationId())
                .gcpKmsKeyRingId(abmBootConfig.getGcpKmsKeyRingId())
                .gcpKmsKey(abmBootConfig.getGcpKmsKey());
    }

}
