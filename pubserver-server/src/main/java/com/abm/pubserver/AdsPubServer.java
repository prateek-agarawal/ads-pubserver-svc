package com.abm.pubserver;

import com.king.pflight.bootstrap.PFlight;
import com.abm.pubserver.bootstrap.AdsPubServerModule;
import com.king.pflight.bootstrap.configuration.BootstrapSetting;

public class AdsPubServer {

    public static void main(String[] args) {

        PFlight.application()
                .setting(BootstrapSetting.STATIC_CONFIG_CASE_SENSITIVE, false)
                .module(AdsPubServerModule.class)
                .start()
                .waitForShutdown();
    }

}
