package com.abm.pubserver.net;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public interface AsyncHttpFetcher {
    CompletableFuture<KingHttpResponse> get(URI url);

    CompletableFuture<KingHttpResponse> get(URI url, Map<CharSequence, CharSequence> headers);

    void get(KingFutureCallback<KingHttpResponse> callback, URI url);

    void get(KingFutureCallback<KingHttpResponse> callback, URI url, Map<CharSequence, CharSequence> headers);

    CompletableFuture<KingHttpResponse> post(URI url, byte[] postBody);

    CompletableFuture<KingHttpResponse> post(URI url, byte[] postBody, Map<CharSequence, CharSequence> headers);

}
