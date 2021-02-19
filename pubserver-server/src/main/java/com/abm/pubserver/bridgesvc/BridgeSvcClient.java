package com.abm.pubserver.bridgesvc;

import com.abm.pubserver.config.BridgeClientConfig;
import com.abm.pubserver.net.AsyncHttpFetcher;
import com.abm.pubserver.net.KingHttpResponse;
import com.google.common.net.HttpHeaders;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
public class BridgeSvcClient {
    private static final String REQUEST_SIGN_ALGORITHM = "HMACSHA256";
    public static final String X_KING_REQUEST_SIGNATURE = "x-king-request-signature";

    private final String BRIDGE_SECURE_URL;
    private final String BRIDGE_CLIENT_URL;
    private final byte[] SHARED_SECRET_KEY;
    private final AsyncHttpFetcher asyncFetcher;

    public BridgeSvcClient(BridgeClientConfig bridgeConfig, AsyncHttpFetcher asyncFetcher) {
        this.SHARED_SECRET_KEY = bridgeConfig.getBridgeSecretKey().getBytes(StandardCharsets.UTF_8);
        this.BRIDGE_SECURE_URL = bridgeConfig.getBridgeSecureUrl();
        this.BRIDGE_CLIENT_URL = bridgeConfig.getBridgeClientUrl();
        this.asyncFetcher = asyncFetcher;
    }

    public CompletableFuture<KingHttpResponse> doSecurePost(byte[] content) {
        String contentType = "application/json; charset=" + StandardCharsets.US_ASCII;
        Map<CharSequence, CharSequence> headers = new HashMap<>();
        headers.put(HttpHeaders.CONTENT_TYPE, contentType);
        headers.put(X_KING_REQUEST_SIGNATURE, createSignature(content));

        CompletableFuture<KingHttpResponse> futureResponse;
        URI bridgeUri;
        try {
            bridgeUri = new URI(BRIDGE_SECURE_URL);
        } catch (URISyntaxException e) {
            log.error("Bridge Service Client failed to call the Bridge Service, Invalid URL {}", BRIDGE_SECURE_URL);
            throw new RuntimeException("Invalid Backend URL for BridgeService.");
        }
        futureResponse = asyncFetcher.post(bridgeUri, content, headers);
        return futureResponse;
    }

    public CompletableFuture<KingHttpResponse> doPost(byte[] content) {
        Map<CharSequence, CharSequence> headers = new HashMap<>();
        headers.put("Content-type", "application/json; charset=UTF-8");

        CompletableFuture<KingHttpResponse> futureResponse;

        URI bridgeUrl;
        try {
            bridgeUrl = new URI(BRIDGE_CLIENT_URL);
        } catch (URISyntaxException e) {
            log.error("Bridge Service Client failed to call Bridge Service, Invalid URL {} ", BRIDGE_CLIENT_URL);
            throw new RuntimeException("Invalid Client URL for BridgeService.");
        }
        futureResponse = asyncFetcher.post(bridgeUrl, content, headers);
        return futureResponse;

    }

    private String createSignature(byte[] data) {
        try {
            SecretKeySpec secretKeySpec = new SecretKeySpec(SHARED_SECRET_KEY, REQUEST_SIGN_ALGORITHM);
            Mac mac = Mac.getInstance(REQUEST_SIGN_ALGORITHM);
            mac.init(secretKeySpec);
            byte[] signatureBytes = mac.doFinal(data);
            return Base64.getEncoder().encodeToString(signatureBytes);
        } catch (Exception e) {
            log.error("Signature creation from data: {0} failed due to an exception: {1}"+ new String(data, StandardCharsets.US_ASCII), e.getMessage());
            return null;
        }
    }
}
