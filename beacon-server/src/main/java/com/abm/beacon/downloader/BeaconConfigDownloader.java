package com.abm.beacon.downloader;

import com.abm.beacon.model.BeaconConfigView;

import java.util.Optional;

public interface BeaconConfigDownloader {
    Optional<BeaconConfigView> getLatestBeaconConfigView();

    Optional<BeaconConfigView> adminRefreshBeaconConfigViewView();
}
