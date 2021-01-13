package com.abm.beacon;

import com.king.pflight.bootstrap.PFlight;
import com.abm.beacon.bootstrap.AdsBeaconServerModule;

public class AdsBeaconServer {

    public static void main(String[] args) {
        PFlight.application()
                .module(AdsBeaconServerModule.class)
                .start()
                .waitForShutdown();
    }

}
