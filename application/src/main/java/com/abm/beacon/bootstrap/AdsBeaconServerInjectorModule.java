package com.abm.beacon.bootstrap;

import com.google.inject.AbstractModule;
import com.king.pflight.bootstrap.application.ApplicationConfiguration;
import com.abm.beacon.bootstrap.AdsBeaconServerModule;

@ApplicationConfiguration(module = AdsBeaconServerModule.class)
public class AdsBeaconServerInjectorModule extends AbstractModule {

    @Override
    protected void configure() {
        // add some bindings
    }

}
