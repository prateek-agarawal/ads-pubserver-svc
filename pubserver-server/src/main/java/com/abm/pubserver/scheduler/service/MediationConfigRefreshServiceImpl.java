package com.abm.pubserver.scheduler.service;

import com.abm.mediation.view.NetworkResult;
import com.abm.mediation.view.NetworkView;
import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.NetworkCache;
import com.abm.pubserver.downloader.MediationConfigDownloader;
import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.AppSetupView;
import lombok.extern.slf4j.Slf4j;

import com.google.inject.Inject;
import java.util.Map;

@Slf4j
public class MediationConfigRefreshServiceImpl implements MediationConfigRefreshService {

    private MediationConfigDownloader mediationConfigDownloader;
    private AppSetupCache appSetupCache;
    private NetworkCache networkCache;

    @Inject
    public MediationConfigRefreshServiceImpl(MediationConfigDownloader mediationConfigDownloader, AppSetupCache appSetupCache, NetworkCache networkCache) {
        this.mediationConfigDownloader = mediationConfigDownloader;
        this.appSetupCache = appSetupCache;
        this.networkCache = networkCache;
    }

    @Override
    public void refreshAppSetupView() throws Exception {
        log.info("Loading app setup view from gcs...");
        AppSetupView appSetupView = mediationConfigDownloader.getLatestAppSetupView()
                .orElseThrow(() -> new Exception("No (newer) app setup view file found"));

        Map<String, AppSetupResult> appSetupResultMap = appSetupView.getAppSetupResultMap();
        appSetupCache.putMultiple(appSetupResultMap);
    }

    @Override
    public void refreshNetworkView() throws Exception {
        log.info("Loading network views from gcs...");
        NetworkView networkView = mediationConfigDownloader.getLatestNetworkView()
                .orElseThrow(() -> new Exception("No (newer) networkviews file found"));

        Map<Integer, NetworkResult> networkViewMap = networkView.getNetworkViewMap();
        networkCache.putMultiple(networkViewMap);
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
