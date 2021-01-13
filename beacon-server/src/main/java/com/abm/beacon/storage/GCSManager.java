package com.abm.beacon.storage;


import com.google.api.gax.paging.Page;
import com.google.cloud.storage.Blob;

import java.util.Map;

public interface GCSManager {
    Page<Blob> getObjectsByPrefix(String bucketName, String prefix);
}
