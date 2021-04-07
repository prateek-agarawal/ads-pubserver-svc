package com.abm.pubserver.downloader;

import com.abm.mediation.view.NetworkView;
import com.abm.mediation.view.AppSetupView;

import java.util.Optional;

public interface MediationConfigDownloader {
    Optional<AppSetupView> getLatestAppSetupView();

    Optional<NetworkView> getLatestNetworkView();

    Optional<AppSetupView> adminRefreshAppSetupView();

    Optional<NetworkView> adminRefreshNetworkView();

}
