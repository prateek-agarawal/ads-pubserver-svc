package com.abm.pubserver.cache;

import com.abm.mediation.view.AppSetupResult;
import com.abm.mediation.view.NetworkResult;

public interface CacheFacade {

    NetworkResult getNetworkById(Integer networkId) throws Exception;

    AppSetupResult getAppSetupResult(String appSetupKey) throws Exception;

}