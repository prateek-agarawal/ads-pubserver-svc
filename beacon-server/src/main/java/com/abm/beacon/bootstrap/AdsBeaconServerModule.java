package com.abm.beacon.bootstrap;

import com.abm.beacon.config.ABMBootConfig;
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
import com.king.pflight.http.rest.security.bootstrap.HttpRestSecurityModule;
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

import com.abm.beacon.AdsBeaconServer;
import com.abm.beacon.bootstrap.AdsBeaconServerModuleLifeCycle;

@DependsOn({
    CacheModule.class,
    HttpRestSecurityModule.class,
    HttpRestModule.class,
    HttpServerModule.class,
    LocalConfigModule.class,
    KingServiceModule.class,
    ABMConfigModule.class
})
public class AdsBeaconServerModule implements EmptyConfigurationModule {

    private static final StaticConfig staticConfig = StaticConfigReader.load("/Users/nageswara.velaga/Desktop/Project/ssp_workspace/ads-beacon-server/beacon-server/src/dist/siteconfig/local/application.properties");
    static final ABMBootConfig abmBootConfig = staticConfig.get("abmBootConfig", ABMBootConfig.class);

    @Override
    public void configure(Application application) {
        application
            .manage(AdsBeaconServerModuleLifeCycle.class)
            .configure(CoreModule.class, this::configureCoreModule)
            .configure(KingServiceModule.class, this::configureKingService)
            .configure(HttpServerModule.class, this::configureHttpServer)
            .configure(ABMConfigModule.class, this::configureABMConfigModule)
            .configure(HttpRestModule.class, this::configureHttpRest);
    }

    private void configureCoreModule(CoreModuleConfiguration coreModuleConfiguration) {
        coreModuleConfiguration.kingApp(KingApp.TEST)
                .metrics().meterStoreRefresh(TimeScale.SECOND); //TODO change app name
    }

    private void configureKingService(KingServiceModuleConfiguration configuration) {
        configuration
            .bootstrapClass(AdsBeaconServer.class)
            .addHealthCheck("adsbeaconserver", () -> ComponentHealth.from(ComponentStatus.ONLINE));
    }

    private void configureHttpServer(HttpServerModuleConfiguration configuration) {
        configuration.external();
    }

    private void configureHttpRest(HttpRestModuleConfiguration configuration) {
        configuration
            .external()
            .application("")
            .packages("com.abm.beacon.resources");
    }

    private void configureABMConfigModule(ABMConfigModuleConfiguration configuration) {
        configuration
                .gcpProjectId(abmBootConfig.getGcpProjectId())
                .gcpLocationId(abmBootConfig.getGcpLocationId())
                .gcpKmsKeyRingId(abmBootConfig.getGcpKmsKeyRingId())
                .gcpKmsKey(abmBootConfig.getGcpKmsKey());
    }

}
