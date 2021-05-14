package com.abm.pubserver.downloader;

import com.abm.mediation.view.BeaconConfigView;

import java.util.Optional;

public interface BeaconConfigDownloader {
    Optional<BeaconConfigView> getLatestBeaconConfigView();

    Optional<BeaconConfigView> adminRefreshBeaconConfigView();
}
