package com.abm.pubserver.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Beacon {
    Integer beaconId;
    String eventType;
    String pixel;
    Map<String,String> beaconParams;
}
