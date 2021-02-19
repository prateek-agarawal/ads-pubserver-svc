package com.abm.pubserver.net;

public interface AsyncHttpFetcherProvider {

    AsyncHttpFetcher get(HttpConfig config);
}
