package com.abm.pubserver.bridgesvc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;

import java.util.UUID;

public class BridgeJsonDecorator {
    private final static Gson GSON = new GsonBuilder().create();
    private final  String jsonrpc = "2.0";
    private String method;
    private Long id;
    private JsonArray params;

    public BridgeJsonDecorator(String method) {
        this.method = method;
        this.id = UUID.randomUUID().getLeastSignificantBits();
        params = new JsonArray();
    }

    public void addParameter(Object param){
        params.add(GSON.toJsonTree(param));

    }
}