package com.abm.pubserver.scheduler.service;

public interface MediationConfigRefreshService {

    void refreshAppSetupView() throws Exception;

    boolean adminRefreshAppSetupCache();
}
