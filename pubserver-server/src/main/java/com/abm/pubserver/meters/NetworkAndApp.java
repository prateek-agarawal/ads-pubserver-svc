package com.abm.pubserver.meters;

import java.util.Objects;

public class NetworkAndApp {

    final Integer networkId;

    final Integer publisherAppId;

    public NetworkAndApp(Integer networkId, Integer publisherAppId) {

        this.networkId = networkId;
        this.publisherAppId = publisherAppId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NetworkAndApp that = (NetworkAndApp) o;

        boolean networkIdEquals = (this.networkId == null && that.networkId == null)
                || (this.networkId != null && this.networkId.equals(that.networkId));
        boolean appIdEquals = (this.publisherAppId == null && that.publisherAppId == null)
                || (this.publisherAppId != null && this.publisherAppId.equals(that.publisherAppId));

        return (networkIdEquals && appIdEquals);
    }

    @Override
    public int hashCode() {
        return Objects.hash(networkId, publisherAppId);
    }
}