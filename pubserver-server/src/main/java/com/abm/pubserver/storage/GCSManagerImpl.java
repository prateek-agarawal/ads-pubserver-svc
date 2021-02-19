package com.abm.pubserver.storage;

import com.abm.pubserver.config.GCSConfig;
import com.abm.pubserver.storage.util.GCPCredentialUtil;
import com.google.api.gax.paging.Page;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;

@Slf4j
public class GCSManagerImpl implements GCSManager {

    private final Storage storage;

    @Inject
    public GCSManagerImpl(GCSConfig gcsConfig) throws Exception {

        if (gcsConfig.getCredentialPath().isEmpty()) {
            //use ADC
            this.storage = StorageOptions
                    .newBuilder()
                    .setCredentials(ServiceAccountCredentials.getApplicationDefault())
                    .build()
                    .getService();
        } else {
            GoogleCredential googleCredential = GoogleCredential.builder()
                    .credential(GCPCredentialUtil.loadFromStatic(gcsConfig.getCredentialPath()))
                    .scope(gcsConfig.getScope())
                    .build();

            this.storage = StorageOptions
                    .newBuilder()
                    .setCredentials(googleCredential.getCredential())
                    .build()
                    .getService();
        }

    }

    @Override
    public Page<Blob> getObjectsByPrefix(String bucketName, String prefix) {
        try {
            return storage.list(bucketName, Storage.BlobListOption.prefix(prefix));
        } catch (Exception e) {
            log.error("Failed to get object by prefix [{}] due to: ", prefix, e);
        }
        return null;
    }

}
