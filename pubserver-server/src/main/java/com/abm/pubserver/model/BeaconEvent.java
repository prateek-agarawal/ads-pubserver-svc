package com.abm.pubserver.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class BeaconEvent {

    public int beaconDefinitionId;
    public Integer publisherAppId;
    public String beaconType;
    public long coreUserId;
    public long orderId;
    public long creativeId;
    public long lineItemId;
    public String apiKey;
    public String platform;
    public String question;
    public String response;
    Map<String,Object> beaconParams;


}
