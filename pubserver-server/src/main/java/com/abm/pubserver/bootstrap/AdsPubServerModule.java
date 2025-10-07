package com.abm.pubserver.bootstrap;

import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.config.CoreHttpClientConfig;
import com.king.core.servero.http.DefaultMimeTypeResolver;
import com.king.core.servero.http.GzipFilter;
import com.king.metrics.util.TimeScale;
import com.king.pflight.bootstrap.application.Application;
import com.king.pflight.bootstrap.application.DependsOn;
import com.king.pflight.bootstrap.application.EmptyConfigurationModule;
import com.king.pflight.core.bootstrap.CoreModule;
import com.king.pflight.core.bootstrap.CoreModuleConfiguration;
import com.king.pflight.config.StaticConfig;
import com.king.pflight.http.client.bootstrap.HttpClientModule;
import com.king.pflight.http.client.bootstrap.HttpClientModuleConfiguration;
import com.king.pflight.http.rest.bootstrap.HttpRestModule;
import com.king.pflight.http.server.bootstrap.HttpServerConfiguration;
import com.king.pflight.http.server.bootstrap.HttpServerModule;
import com.king.pflight.service.bootstrap.KingServiceModule;
import com.king.pflight.http.server.bootstrap.HttpServerModuleConfiguration;
import com.king.pflight.http.rest.bootstrap.HttpRestModuleConfiguration;
import com.king.pflight.service.bootstrap.KingServiceModuleConfiguration;

import com.abm.pubserver.AdsPubServer;

import java.util.Optional;

@DependsOn({
    HttpRestModule.class,
    HttpServerModule.class,
    HttpClientModule.class,
    KingServiceModule.class,
})
public class AdsPubServerModule implements EmptyConfigurationModule {

    private final AdsPubServerConfig ADS_PUB_SERVER_CONFIG;
    private final CoreHttpClientConfig coreHttpClientConfig;

    public AdsPubServerModule(StaticConfig staticConfig){
        this.ADS_PUB_SERVER_CONFIG = staticConfig.get("adspubserver", AdsPubServerConfig.class);
        this.coreHttpClientConfig = staticConfig.get("core.httpclient", CoreHttpClientConfig.class);
    }

    @Override
    public void configure(Application application) {
        application
            .configure(CoreModule.class, this::configureCoreModule)
            .configure(KingServiceModule.class, this::configureKingService)
            .configure(HttpServerModule.class, this::configureHttpServer)
            .configure(HttpServerModule.class, this::configureHttpServerForInternal)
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
        coreModuleConfiguration
                .metrics().meterStoreRefresh(TimeScale.SECOND);
    }

    private void configureKingService(KingServiceModuleConfiguration configuration) {
        configuration
                .bootstrapClass(AdsPubServer.class);
    }

    private void configureHttpServer(HttpServerModuleConfiguration configuration) {
        configuration
                .external()
                .options(httpServerOptions ->
                            httpServerOptions
                            .setCompressionLevel(8)
                            .setCompressionSupported(true)
                        )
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

}
