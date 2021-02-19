package com.abm.pubserver;

import com.king.pflight.bootstrap.PFlight;
import com.abm.pubserver.bootstrap.AdsPubServerModule;

public class AdsPubServer {

    public static void main(String[] args) {
        PFlight.application()
                .module(AdsPubServerModule.class)
                .start()
                .waitForShutdown();
    }

}
