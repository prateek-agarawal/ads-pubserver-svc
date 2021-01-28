package com.abm.beacon.downloader;

import com.abm.beacon.model.AppSetupView;

import java.util.Optional;

public interface MediationConfigDownloader {
    Optional<AppSetupView> getLatestAppSetupView();

    Optional<AppSetupView> adminRefreshAppSetupView();

}
