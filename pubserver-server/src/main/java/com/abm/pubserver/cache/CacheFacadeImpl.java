package com.abm.pubserver.cache;

import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.NetworkResult;

import com.google.inject.Inject;

public class CacheFacadeImpl implements CacheFacade {

    private AppSetupCache appSetupCache;
    private NetworkCache networkCache;

    @Inject
    public CacheFacadeImpl(AppSetupCache appSetupCache,
                           NetworkCache networkCache) {
        this.appSetupCache = appSetupCache;
        this.networkCache = networkCache;
    }

    @Override
    public AppSetupResult getAppSetupResult(String appSetupKey) {
        return appSetupCache.get(appSetupKey);
    }


    @Override
    public NetworkResult getNetworkById(Integer networkId) throws Exception {
        return networkCache.get(networkId);
    }
}