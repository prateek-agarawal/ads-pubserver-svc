package com.abm.pubserver.net;

import java.util.List;
import java.util.Map;

public interface KingHttpResponse {
    int getStatus();

    String getHttpVersion();

    String getStatusReason();

    byte[] getData();

    String getHeader(String headerName);

    List<String> getHeaders(String headerName);

    List<Map.Entry<String, String>> getAllHeaders();

    String getBody();
}
