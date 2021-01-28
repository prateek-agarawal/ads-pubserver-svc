package com.abm.beacon.scheduler.service;

public interface MediationConfigRefreshService {

    void refreshAppSetupView() throws Exception;

    boolean adminRefreshAppSetupCache();
}
