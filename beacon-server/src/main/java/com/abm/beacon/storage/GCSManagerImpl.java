package com.abm.beacon.storage;

import com.abm.beacon.config.GCSConfig;
import com.abm.beacon.storage.util.GCPCredentialUtil;
import com.google.api.gax.paging.Page;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.CopyWriter;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.common.base.Strings;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

import javax.inject.Inject;
import java.util.Map;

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
