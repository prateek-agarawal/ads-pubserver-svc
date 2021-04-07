package com.abm.pubserver.cache;

import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.NetworkResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class CacheFacadeTest {

    private static AppSetupResult mockedSetupResult;

    private static CacheFacade cacheFacade;
    private static AppSetupCache appSetupCache;
    private static NetworkCache networkCache;
    private static NetworkResult mockedNetworkResult;

    @BeforeEach
    public void initialize() {
        appSetupCache = mock(AppSetupCache.class);
        networkCache = mock(NetworkCache.class);

        cacheFacade = new CacheFacadeImpl(
                appSetupCache,
                networkCache);
        mockedSetupResult = createNewAppSetupResult();
        mockedNetworkResult = buildNetworkResult();
    }

    @Test
    public void testAppSetupResult_alreadyInCache() throws Exception {
        String testKey = "app-setup-key-1";
        when(appSetupCache.get(testKey)).thenReturn(mockedSetupResult);
        AppSetupResult result = cacheFacade.getAppSetupResult(testKey);
        assertEquals(mockedSetupResult, result);
    }

    @Test
    public void testAppSetupResult_notInCache() throws Exception {
        String testKey = "app-setup-key-3";
        when(appSetupCache.get(testKey)).thenReturn(null);
        AppSetupResult result = cacheFacade.getAppSetupResult(testKey);

        assertNull(result);
    }

    @Test
    public void testNetworkResult_fromCache() throws Exception {
        Integer networkId = 4;
        when(networkCache.get(networkId)).thenReturn(mockedNetworkResult);
        NetworkResult networkResult = cacheFacade.getNetworkById(networkId);
        assertEquals(networkResult.getExt().get("vast_tag_uri"), "http://amazon_uri");
        assertEquals(mockedNetworkResult, networkResult);
    }

    private static AppSetupResult createNewAppSetupResult() {
        AppSetupResult result = new AppSetupResult();
        result.setBundleId("com.abm.test.bundleid");
        result.setPublisherName("king");
        result.setAppName("igor");
        result.setAppSetupId(100);
        result.setAbmAppId(100);
        result.setPlatform("testOs");
        return result;
    }

    private NetworkResult buildNetworkResult() {
        Map<String, String> kv = new HashMap<>();
        kv.put("vast_tag_uri", "http://amazon_uri");
        NetworkResult network = new NetworkResult();
        network.setName("amazon");
        network.setDisplayName("amazon");
        network.setExtNetworkId("");
        network.setIsEnabled(1);
        network.setExt(kv);

        return network;
    }
}
