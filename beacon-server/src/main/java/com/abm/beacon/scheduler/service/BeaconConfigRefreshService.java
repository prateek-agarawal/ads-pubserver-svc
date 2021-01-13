package com.abm.beacon.scheduler.service;

public interface BeaconConfigRefreshService {

    void refreshBeaconConfigView() throws Exception;

    boolean adminRefreshBeaconConfigCache();
}
