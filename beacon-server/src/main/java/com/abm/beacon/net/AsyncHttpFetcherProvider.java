package com.abm.beacon.net;

import com.abm.beacon.config.DefaultHttpConfig;

public interface AsyncHttpFetcherProvider {

    AsyncHttpFetcher get(HttpConfig config);
}
