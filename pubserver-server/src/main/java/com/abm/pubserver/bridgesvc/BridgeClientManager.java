package com.abm.pubserver.bridgesvc;

import com.abm.pubserver.net.KingHttpResponse;

import java.util.concurrent.CompletableFuture;


public interface BridgeClientManager {
    CompletableFuture<KingHttpResponse> doSecurePost(byte[] content);

    CompletableFuture<KingHttpResponse> doPost(byte[] content);
}
