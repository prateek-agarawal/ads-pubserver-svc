package com.abm.pubserver.model;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UserstoreEvent {
    public String coreUserId;
    public String apiKey;
    public String lineItemId;
    public String creativeId;
    public String adUnitId;
    public String event;
    public String timestamp;
}
