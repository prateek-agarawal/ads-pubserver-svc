package com.abm.pubserver.net;

public interface KingFutureCallback<T> {
    void onSuccess(T response);

    void onError(Exception exception);
}
