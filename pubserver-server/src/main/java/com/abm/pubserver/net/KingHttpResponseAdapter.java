package com.abm.pubserver.net;

import com.king.platform.net.http.HttpResponse;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class KingHttpResponseAdapter implements KingHttpResponse {
    private final HttpResponse<byte[]> adaptee;

    public KingHttpResponseAdapter(HttpResponse<byte[]> adaptee) {
        this.adaptee = adaptee;
    }

    public int getStatus() {
        return this.adaptee.getStatusCode();
    }

    public String getHttpVersion() {
        return this.adaptee.getHttpVersion();
    }

    public String getStatusReason() {
        return this.adaptee.getStatusReason();
    }

    public byte[] getData() {
        return this.adaptee.getBody();
    }

    public String getHeader(String headerName) {
        return this.adaptee.getHeader(headerName);
    }

    public List<String> getHeaders(String headerName) {
        return this.adaptee.getHeaders(headerName);
    }

    public List<Map.Entry<String, String>> getAllHeaders() {
        return this.adaptee.getAllHeaders();
    }

    public String getBody() {
        return new String(this.getData(), StandardCharsets.UTF_8);
    }
}
