package com.abm.beacon.scheduler.service;

import com.abm.beacon.cache.BeaconCache;
import com.abm.beacon.downloader.BeaconConfigDownloader;
import com.abm.beacon.model.Beacon;
import com.abm.beacon.model.BeaconConfigView;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import java.util.Map;

@Slf4j
public class BeaconConfigRefreshServiceImpl implements BeaconConfigRefreshService {

    private BeaconConfigDownloader beaconConfigDownloader;
    private BeaconCache beaconCache;

    @Inject
    public BeaconConfigRefreshServiceImpl(BeaconConfigDownloader beaconConfigDownloader, BeaconCache beaconCache){
        this.beaconConfigDownloader = beaconConfigDownloader;
        this.beaconCache = beaconCache;
    }

    @Override
    public void refreshBeaconConfigView() throws Exception {
        log.info("Loading beacon config view from gcs...");
        BeaconConfigView beaconConfigView = beaconConfigDownloader.getLatestBeaconConfigView()
                .orElseThrow(() -> new Exception("No (newer) beacon config file found"));

        Map<Integer, Beacon> beaconMap= beaconConfigView.getBeacons();
        beaconCache.putMultiple(beaconMap);
    }

    @Override
    public boolean adminRefreshBeaconConfigCache() {
        log.info("Triggering beacon config cache refresh via admin api...");
        BeaconConfigView beaconConfigView = beaconConfigDownloader.adminRefreshBeaconConfigViewView().orElse(null);

        if (beaconConfigView != null) {
            Map<Integer, Beacon> beaconMap = beaconConfigView.getBeacons();
            beaconCache.clear();
            beaconCache.putMultiple(beaconMap);
            log.debug("Beacon cache was loaded with {} :", beaconMap.toString());
            return true;
        }
        return false;
    }
}
