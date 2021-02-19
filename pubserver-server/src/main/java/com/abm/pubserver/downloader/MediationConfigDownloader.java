package com.abm.pubserver.downloader;

import com.abm.pubserver.model.AppSetupView;

import java.util.Optional;

public interface MediationConfigDownloader {
    Optional<AppSetupView> getLatestAppSetupView();

    Optional<AppSetupView> adminRefreshAppSetupView();

}
