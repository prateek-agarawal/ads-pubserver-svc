package com.abm.beacon.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
public class BeaconRequest {

    public int beaconDefinitionId;
    public int publisherId;
    public String beaconType;
    Map<String,String> beaconParams;
    public int testField;

}
