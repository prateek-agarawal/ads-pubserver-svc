package com.abm.pubserver.storage;


import com.google.api.gax.paging.Page;
import com.google.cloud.storage.Blob;

public interface GCSManager {
    Page<Blob> getObjectsByPrefix(String bucketName, String prefix);
}
