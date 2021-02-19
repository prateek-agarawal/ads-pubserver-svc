package com.abm.pubserver.bridgesvc;

import com.king.constants.EventParameters;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
public class EventTrackingRequest extends BridgeServiceRequest {
    public Integer publisherAppId;
    public long eventType;
    public EventParameters eventParams;

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder()
        .append("RequestType: EventTrackingRequest")
        .append(" PublisherAppId: " + publisherAppId)
        .append(" EventType: " + eventType)
        .append(" EventParams: " + eventParams);
        return builder.toString();
    }
}
