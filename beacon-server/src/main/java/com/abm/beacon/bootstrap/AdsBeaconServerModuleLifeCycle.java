package com.abm.beacon.bootstrap;

import com.abm.beacon.bridgesvc.BeaconServerEventTracker;
import com.abm.beacon.config.AdsBeaconServerConfig;
import com.abm.beacon.exception.BeaconBootstrapException;
import com.abm.beacon.meters.DataDogMeterLogger;
import com.abm.beacon.scheduler.BeaconScheduler;
import com.abm.beacon.scheduler.service.BeaconConfigRefreshService;
import com.abm.beacon.scheduler.service.MediationConfigRefreshService;
import com.king.metrics.logging.MeterLoggerRegistry;
import com.king.metrics.metering.MeterDeclaration;
import com.king.metrics.util.MeterTaskScheduler;
import com.king.pflight.bootstrap.application.ModuleLifeCycle;
import com.king.pflight.bootstrap.signals.Signal;
import com.king.pflight.bootstrap.signals.Signals;
import com.king.pflight.core.config.StaticConfig;
import com.timgroup.statsd.StatsDClient;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.net.InetAddress;

@Slf4j
@Singleton
public class AdsBeaconServerModuleLifeCycle implements ModuleLifeCycle {

    private final BeaconScheduler beaconScheduler;
    private final BeaconConfigRefreshService beaconConfigRefreshService;
    private final MediationConfigRefreshService mediationConfigRefreshService;
    private final BeaconServerEventTracker beaconServerEventTracker;
    private final AdsBeaconServerConfig adsBeaconServerConfig;
    private final MeterLoggerRegistry meterLoggerRegistry;
    private final MeterTaskScheduler meterTaskScheduler;
    private final StatsDClient statsDClient;

    @Inject
    public AdsBeaconServerModuleLifeCycle(BeaconScheduler beaconScheduler, BeaconConfigRefreshService beaconConfigRefreshService,
                                          MediationConfigRefreshService mediationConfigRefreshService,
                                          BeaconServerEventTracker beaconServerEventTracker, StaticConfig config,
                                          MeterLoggerRegistry meterLoggerRegistry, MeterTaskScheduler meterTaskScheduler,
                                          StatsDClient statsDClient) {
        this.beaconScheduler = beaconScheduler;
        this.beaconConfigRefreshService = beaconConfigRefreshService;
        this.mediationConfigRefreshService = mediationConfigRefreshService;
        this.beaconServerEventTracker = beaconServerEventTracker;
        this.meterLoggerRegistry = meterLoggerRegistry;
        this.meterTaskScheduler = meterTaskScheduler;
        this.statsDClient = statsDClient;
        this.adsBeaconServerConfig =  config.get("adsbeaconserver", AdsBeaconServerConfig.class);
    }

    @Override
    public Signal start() {
        log.info("Bootstrap to start service....");

        try {
            if(adsBeaconServerConfig.isSchedulerOn()){
                if (adsBeaconServerConfig.isBeaconConfSchedulerOn()) {
                    beaconConfigRefreshService.refreshBeaconConfigView(); //For Bootstrapping
                }
                if (adsBeaconServerConfig.isMedConfSchedulerOn()) {
                    mediationConfigRefreshService.refreshAppSetupView(); //For Bootstrapping
                }
            }
            beaconScheduler.run();

            // Register for meter logging
            MeterDeclaration.TagValue envTag = MeterDeclaration.buildTagValue("env", adsBeaconServerConfig.getEnvironment());

            String hostName = InetAddress.getLocalHost().getHostName();
            MeterDeclaration.TagValue hostNameTag = MeterDeclaration.buildTagValue("podHostName", "localhost");

            if (hostName != null) {
                hostNameTag = MeterDeclaration.buildTagValue("podHostName", hostName);
            }

            meterLoggerRegistry.register(new DataDogMeterLogger(statsDClient, meterTaskScheduler, envTag, hostNameTag));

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
