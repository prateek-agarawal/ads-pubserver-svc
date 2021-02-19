package com.abm.pubserver.scheduler.service;

import com.abm.pubserver.cache.BeaconCache;
import com.abm.pubserver.downloader.BeaconConfigDownloader;
import com.abm.pubserver.model.Beacon;
import com.abm.pubserver.model.BeaconConfigView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.mockito.internal.verification.VerificationModeFactory.times;

public class BeaconConfigRefreshServiceTest {

    private BeaconConfigDownloader beaconConfigDownloader;
    private BeaconCache beaconCache;

    private BeaconConfigRefreshService beaconConfigRefreshService;

    BeaconConfigView beaconConfigView;

    @BeforeEach
    void setUp() {
        beaconConfigDownloader = mock(BeaconConfigDownloader.class);
        beaconCache = mock(BeaconCache.class);

        beaconConfigRefreshService = new BeaconConfigRefreshServiceImpl(beaconConfigDownloader,beaconCache);

        beaconConfigView = new BeaconConfigView();
    }

    @Test
    void testRefreshBeaconConfig_hasNewerView() throws Exception {
        setBeacons();
        when(beaconConfigDownloader.getLatestBeaconConfigView()).thenReturn(java.util.Optional.ofNullable(beaconConfigView));
        beaconConfigRefreshService.refreshBeaconConfigView();
        verify(beaconConfigDownloader, times(1)).getLatestBeaconConfigView();
        verify(beaconCache, times(1)).putMultiple(anyMap());
    }

    @Test
    void testRefreshBeaconConfig_NoNewerView() throws Exception {
        setBeacons();
        when(beaconConfigDownloader.getLatestBeaconConfigView()).thenReturn(null);
        assertThrows(Exception.class, () -> {
            beaconConfigRefreshService.refreshBeaconConfigView();
        });
    }

    private  void setBeacons(){
        Beacon beacon1 = new Beacon();
        beacon1.setBeaconId(1);

        Beacon beacon2 = new Beacon();
        beacon2.setBeaconId(2);

        Map<Integer,Beacon> beacons = new HashMap<>();
        beacons.put(1, beacon1);
        beacons.put(2, beacon2);

        beaconConfigView.setBeacons(beacons);
    }


}
