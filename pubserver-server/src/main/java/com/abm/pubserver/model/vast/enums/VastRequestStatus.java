package com.abm.pubserver.model.vast.enums;

public enum VastRequestStatus {
    SUCCESS(0),
    FAILURE(1),
    ERROR(2);

    public int code;

    VastRequestStatus(int code) {
        this.code = code;
    }
}