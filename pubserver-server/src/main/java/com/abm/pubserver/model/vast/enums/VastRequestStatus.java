package com.abm.pubserver.model.vast.enums;

public enum VastRequestStatus {
    SUCCESS(0),
    FAIL(1),
    ERROR(2);

    public int code;

    VastRequestStatus(int code) {
        this.code = code;
    }
}