package com.abm.pubserver.scheduler.service;

public interface BeaconConfigRefreshService {

    void refreshBeaconConfigView() throws Exception;

    boolean adminRefreshBeaconConfigCache();
}
