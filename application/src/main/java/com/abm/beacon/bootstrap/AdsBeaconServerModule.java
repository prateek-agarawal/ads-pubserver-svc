package com.abm.beacon.bootstrap;

import com.king.pflight.bootstrap.application.Application;
import com.king.pflight.bootstrap.application.DependsOn;
import com.king.pflight.bootstrap.application.EmptyConfigurationModule;
import com.king.pflight.core.bootstrap.CoreModule;
import com.king.pflight.cache.bootstrap.CacheModule;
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
    KingServiceModule.class
})
public class AdsBeaconServerModule implements EmptyConfigurationModule {

    @Override
    public void configure(Application application) {
        application
            .manage(AdsBeaconServerModuleLifeCycle.class)
            .configure(CoreModule.class, configuration -> configuration.kingApp(KingApp.TEST))
            .configure(KingServiceModule.class, this::configureKingService)
            .configure(HttpServerModule.class, this::configureHttpServer)
            .configure(HttpRestModule.class, this::configureHttpRest);
    }

    private void configureKingService(KingServiceModuleConfiguration configuration) {
        configuration
            .bootstrapClass(AdsBeaconServer.class)
            .addHealthCheck("default", () -> ComponentHealth.from(ComponentStatus.ONLINE));
    }

    private void configureHttpServer(HttpServerModuleConfiguration configuration) {
        configuration.external();
    }

    private void configureHttpRest(HttpRestModuleConfiguration configuration) {
        configuration
            .external()
            .defaultApplication()
            .packages("com.abm.beacon.resources");
    }

}
