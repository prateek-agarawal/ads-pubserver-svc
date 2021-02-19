package com.abm.pubserver.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BeaconConfigView {
    Map<Integer,Beacon> beacons;
}
