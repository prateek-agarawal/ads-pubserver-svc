package com.abm.pubserver.scheduler.service;

import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.downloader.MediationConfigDownloader;
import com.abm.pubserver.model.AppSetupResult;
import com.abm.pubserver.model.AppSetupView;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import java.util.Map;

@Slf4j
public class MediationConfigRefreshServiceImpl implements MediationConfigRefreshService{

    private MediationConfigDownloader mediationConfigDownloader;
    private AppSetupCache appSetupCache;

    @Inject
    public MediationConfigRefreshServiceImpl(MediationConfigDownloader mediationConfigDownloader, AppSetupCache appSetupCache){
        this.mediationConfigDownloader = mediationConfigDownloader;
        this.appSetupCache = appSetupCache;
    }

    @Override
    public void refreshAppSetupView() throws Exception {
        log.info("Loading app setup view from gcs...");
        AppSetupView appSetupView = mediationConfigDownloader.getLatestAppSetupView()
                .orElseThrow(() -> new Exception("No (newer) app setup view file found"));

        Map<String, AppSetupResult> appSetupResultMap= appSetupView.getAppSetupResultMap();
        appSetupCache.putMultiple(appSetupResultMap);
    }

    @Override
    public boolean adminRefreshAppSetupCache() {
        log.info("Triggering app setup cache refresh via admin api...");
        AppSetupView appSetupView = mediationConfigDownloader.adminRefreshAppSetupView().orElse(null);

        if (appSetupView != null) {
            Map<String, AppSetupResult> appSetupResultMap = appSetupView.getAppSetupResultMap();
            appSetupCache.clear();
            appSetupCache.putMultiple(appSetupResultMap);
            log.debug("AppSetup cache was loaded with {} :", appSetupResultMap.toString());
            return true;
        }
        return false;
    }
}
