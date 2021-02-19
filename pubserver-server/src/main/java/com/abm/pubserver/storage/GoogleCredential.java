package com.abm.pubserver.storage;

/*
 * (c) abm.com Ltd 2021
 */

import com.google.auth.oauth2.GoogleCredentials;
import lombok.Builder;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import static com.google.common.collect.Lists.newArrayList;

@Builder
public class GoogleCredential {
    private String scope;
    private String credential;

    public GoogleCredentials getCredential() throws IOException {
        GoogleCredentials credentials;
        credentials = GoogleCredentials
                .fromStream(new ByteArrayInputStream(credential.getBytes()))
                .createScoped(newArrayList(scope));

        credentials.refreshIfExpired();
        return credentials;
    }
}
