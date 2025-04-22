package com.abm.pubserver.constants;

import java.text.MessageFormat;

public enum LogMessages {
    ABMPUBSERV01("ABM-PUBSERV-01", "Invalid request"); //"No vast tag uri from network ext"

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
