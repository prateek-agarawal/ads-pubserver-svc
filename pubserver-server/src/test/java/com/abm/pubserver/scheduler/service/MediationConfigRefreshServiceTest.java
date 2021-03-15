package com.abm.pubserver.scheduler.service;

import com.abm.pubserver.cache.AppSetupCache;
import com.abm.pubserver.cache.NetworkCache;
import com.abm.pubserver.downloader.MediationConfigDownloader;
import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.AppSetupView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.mockito.internal.verification.VerificationModeFactory.times;

public class MediationConfigRefreshServiceTest {

    private MediationConfigDownloader mediationConfigDownloader;
    private AppSetupCache appSetupCache;
    private NetworkCache networkCache;

    private MediationConfigRefreshService mediationConfigRefreshService;

    AppSetupView appSetupView;

    @BeforeEach
    void setUp() {
        mediationConfigDownloader = mock(MediationConfigDownloader.class);
        appSetupCache = mock(AppSetupCache.class);
        networkCache = mock(NetworkCache.class);

        mediationConfigRefreshService = new MediationConfigRefreshServiceImpl(mediationConfigDownloader,appSetupCache, networkCache);

        appSetupView = new AppSetupView();
    }

    @Test
    void testRefreshAppSetup_hasNewerView() throws Exception {
        setAppSetupView();
        when(mediationConfigDownloader.getLatestAppSetupView()).thenReturn(java.util.Optional.ofNullable(appSetupView));
        mediationConfigRefreshService.refreshAppSetupView();
        verify(mediationConfigDownloader, times(1)).getLatestAppSetupView();
        verify(appSetupCache, times(1)).putMultiple(anyMap());
    }

    @Test
    void testRefreshAppSetup_NoNewerView() throws Exception {
        setAppSetupView();
        when(mediationConfigDownloader.getLatestAppSetupView()).thenReturn(null);
        assertThrows(Exception.class, () -> {
            mediationConfigRefreshService.refreshAppSetupView();
        });
    }

    private  void setAppSetupView(){
        Map<String, AppSetupResult> data = new HashMap<>();
        AppSetupResult appSetupResult1 = new AppSetupResult();
        appSetupResult1.setAbmAppId(12);
        appSetupResult1.setKingAppId(234);
        data.put("xyz", appSetupResult1);

        AppSetupResult appSetupResult2 = new AppSetupResult();
        appSetupResult2.setAbmAppId(12);
        appSetupResult2.setKingAppId(234);
        data.put("abc", appSetupResult1);
        appSetupView.setAppSetupResultMap(data);
    }


}
