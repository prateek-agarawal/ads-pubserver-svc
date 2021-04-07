package com.abm.pubserver.bootstrap;

import com.abm.pubserver.bridgesvc.PubServerEventTracker;
import com.abm.pubserver.config.AdsPubServerConfig;
import com.abm.pubserver.exception.BeaconBootstrapException;
import com.abm.pubserver.meters.DataDogMeterLogger;
import com.abm.pubserver.scheduler.PubServerScheduler;
import com.abm.pubserver.scheduler.service.BeaconConfigRefreshService;
import com.abm.pubserver.scheduler.service.MediationConfigRefreshService;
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
public class AdsPubServerModuleLifeCycle implements ModuleLifeCycle {

    private final PubServerScheduler beaconScheduler;
    private final BeaconConfigRefreshService beaconConfigRefreshService;
    private final MediationConfigRefreshService mediationConfigRefreshService;
    private final PubServerEventTracker pubServerEventTracker;
    private final AdsPubServerConfig adsPubServerConfig;
    private final MeterLoggerRegistry meterLoggerRegistry;
    private final MeterTaskScheduler meterTaskScheduler;
    private final StatsDClient statsDClient;

    @Inject
    public AdsPubServerModuleLifeCycle(PubServerScheduler beaconScheduler, BeaconConfigRefreshService beaconConfigRefreshService,
                                       MediationConfigRefreshService mediationConfigRefreshService,
                                       PubServerEventTracker pubServerEventTracker, StaticConfig config,
                                       MeterLoggerRegistry meterLoggerRegistry, MeterTaskScheduler meterTaskScheduler,
                                       StatsDClient statsDClient) {
        this.beaconScheduler = beaconScheduler;
        this.beaconConfigRefreshService = beaconConfigRefreshService;
        this.mediationConfigRefreshService = mediationConfigRefreshService;
        this.pubServerEventTracker = pubServerEventTracker;
        this.meterLoggerRegistry = meterLoggerRegistry;
        this.meterTaskScheduler = meterTaskScheduler;
        this.statsDClient = statsDClient;
        this.adsPubServerConfig =  config.get("adspubserver", AdsPubServerConfig.class);
    }

    @Override
    public Signal start() {
        log.info("Bootstrap to start service....");

        try {
            if(adsPubServerConfig.isSchedulerOn()){
                if (adsPubServerConfig.isBeaconConfSchedulerOn()) {
                    beaconConfigRefreshService.refreshBeaconConfigView(); //For Bootstrapping
                }
                if (adsPubServerConfig.isMedConfSchedulerOn()) {
                    mediationConfigRefreshService.refreshAppSetupView(); //For Bootstrapping
                    mediationConfigRefreshService.refreshNetworkView();
                }
            }
            beaconScheduler.run();

            // Register for meter logging
            MeterDeclaration.TagValue envTag = MeterDeclaration.buildTagValue("env", adsPubServerConfig.getEnvironment());

            String hostName = InetAddress.getLocalHost().getHostName();
            MeterDeclaration.TagValue hostNameTag = MeterDeclaration.buildTagValue("podHostName", "localhost");

            if (hostName != null) {
                hostNameTag = MeterDeclaration.buildTagValue("podHostName", hostName);
            }

            meterLoggerRegistry.register(new DataDogMeterLogger(statsDClient, meterTaskScheduler, envTag, hostNameTag));

            // Starting Bridge Beacon Tracker
            pubServerEventTracker.startQueueProcessor();
        } catch (Exception e) {
            throw new BeaconBootstrapException("BootStrap Failed", e);
        }
        return Signals.raised(AdsPubServerModule.class);
    }

    @Override
    public void stop() {
        log.info("Shutting Down Bridge pubserver Tracker...");
        pubServerEventTracker.stopQueueProcessor();
    }

}
