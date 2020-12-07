package com.abm.beacon.bootstrap;

import com.king.pflight.bootstrap.application.ModuleLifeCycle;
import com.king.pflight.bootstrap.signals.Signal;
import com.king.pflight.bootstrap.signals.Signals;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AdsBeaconServerModuleLifeCycle implements ModuleLifeCycle {

    @Inject
    public AdsBeaconServerModuleLifeCycle() {
    }

    @Override
    public Signal start() {
        // do something on startup

        return Signals.raised(AdsBeaconServerModule.class);
    }

}
