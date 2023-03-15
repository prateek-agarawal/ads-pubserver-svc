package com.abm.pubserver.constants;

import java.text.MessageFormat;

public enum LogMessages {
    BEACONSERVER01("BEACON-SERVER-01", "Beacon Error Code: BEACON-SERVER-01 Invalid Beacon Definition {0} for lineItem {1} and creative {2}"),
    BEACONSERVER02("BEACON-SERVER-02", "Beacon Error Code: BEACON-SERVER-02 Invalid ApiKey {0} for lineItem {1} and creative {2}"),
    BEACONSERVER03("BEACON-SERVER-03", "Beacon Error Code: BEACON-SERVER-03 No ApiKey In The Tracking Event for lineItem {0} and creative {1}"),
    BEACONSERVERTRACK02("BEACON-SERVER-TRACK-02", "Server Error Code: BEACON-SERVER-TRACK-02. Exception happened while retrieving the event from the queue! {0}"),
    BEACONSERVERTRACK03("BEACON-SERVER-TRACK-03", "Server Error Code: BEACON-SERVER-TRACK-03. Failed to Log event [{0}]. Retry counts for this event reached MAX_RETRIES."),

    ABMPUBSERV01("ABM-PUBSERV-01", "Invalid request"), //"No vast tag uri from network ext"

    USESTOREUPDATE_REQUEST("USERSTORE-REQUEST-PARAMS","Processing NRT update request for user {0} with parameters api:{1}, creativeId:{2}, adUnitid:{3},lineItemId:{4}, event: {5} and timestamp: {6}"),
    USERSTOREUPDATE_NRTBUILD_FAILURE("USERSTOREUPDATE-NRTBUILD-FAILURE","Unable to build NRT attribute for user {0} for appid {1}"),
    USERSTOREUPDATE_NRTUPDATE_FAILURE("USERSTOREUPDATE-NRTUPDATE-FAILURE","Unable to update NRT attribute for user {0} for appid {1}");

    private final String id;
    private final String message;
    private final MessageFormat messageFormat;

    LogMessages(String id, String message){
        this.id = id;
        this.message = message;
        this.messageFormat = new MessageFormat(message);
    }

    public String getId() {
        return id;
    }

    public String getMessage(Object... args) {
        if (args == null) {
            return message;
        }
        return messageFormat.format(args);
    }

}
