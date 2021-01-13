package com.abm.beacon.bridgesvc;

import com.abm.beacon.net.KingHttpResponse;

import java.util.concurrent.CompletableFuture;


public interface BridgeClientManager {
    CompletableFuture<KingHttpResponse> doSecurePost(byte[] content);

    CompletableFuture<KingHttpResponse> doPost(byte[] content);
}
