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
    public String question1;
    public String question2;
    public String question3;
    public String question4;
    public String question5;
    Map<String,Object> beaconParams;

}
