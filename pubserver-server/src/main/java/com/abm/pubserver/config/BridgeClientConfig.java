package com.abm.pubserver.config;

/**
 * Configuration for Bridge Service Client in the given Environment.
 */

public class BridgeClientConfig {

    private String bridgeSecretKey;

    private String bridgeSecureUrl;

    private String bridgeClientUrl;


    public String getBridgeSecretKey() { return bridgeSecretKey; }

    public String getBridgeSecureUrl() { return bridgeSecureUrl; }

    public String getBridgeClientUrl() { return bridgeClientUrl; }
}
