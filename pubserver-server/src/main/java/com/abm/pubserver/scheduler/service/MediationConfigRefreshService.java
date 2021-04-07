package com.abm.pubserver.scheduler.service;

public interface MediationConfigRefreshService {

    void refreshAppSetupView() throws Exception;

    void refreshNetworkView() throws Exception;

    boolean adminRefreshAppSetupCache();
}
