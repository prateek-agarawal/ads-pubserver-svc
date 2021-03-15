package com.abm.pubserver.constants;

import java.text.MessageFormat;

public enum ResponseMessages {

    ABMPUBSERV01("ABM-PUBSERV-01", "Invalid request"); //"No vast tag uri from network ext"

    private final String id;
    private final String message;

    ResponseMessages(final String id, final String message) {
        this.id = id;
        this.message = message;
    }

    public String getId() {
        return id;
    }

    public String getMessage(Object... object) {
        if (object == null) {
            return message;
        }
        return new MessageFormat(message).format(object);
    }
}