package com.abm.beacon.bootstrap;

import com.abm.beacon.bridgesvc.BeaconServerEventTracker;
import com.abm.beacon.exception.BeaconBootstrapException;
import com.abm.beacon.scheduler.BeaconScheduler;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import com.king.pflight.bootstrap.application.ModuleLifeCycle;
import com.king.pflight.bootstrap.signals.Signal;
import com.king.pflight.bootstrap.signals.Signals;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.inject.Singleton;

@Slf4j
@Singleton
public class AdsBeaconServerModuleLifeCycle implements ModuleLifeCycle {

    private final BeaconScheduler beaconScheduler;
    private final BeaconConfigRefreshService beaconConfigRefreshService;
    private final BeaconServerEventTracker beaconServerEventTracker;

    @Inject
    public AdsBeaconServerModuleLifeCycle(BeaconScheduler beaconScheduler, BeaconConfigRefreshService beaconConfigRefreshService, BeaconServerEventTracker beaconServerEventTracker) {
        this.beaconScheduler = beaconScheduler;
        this.beaconConfigRefreshService = beaconConfigRefreshService;
        this.beaconServerEventTracker = beaconServerEventTracker;
    }

    @Override
    public Signal start() {
        log.info("Bootstrap to start service....");

        try {
            beaconConfigRefreshService.refreshBeaconConfigView(); //For Bootstrapping

            beaconScheduler.run();

            // Starting Bridge Beacon Tracker
            beaconServerEventTracker.startQueueProcessor();
        } catch (Exception e) {
            throw new BeaconBootstrapException("BootStrap Failed", e);
        }
        return Signals.raised(AdsBeaconServerModule.class);
    }

    @Override
    public void stop() {
        log.info("Shutting Down Bridge Beacon Tracker...");
        beaconServerEventTracker.stopQueueProcessor();
    }

}
